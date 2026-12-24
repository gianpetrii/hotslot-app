import { createHash, createHmac, createPrivateKey, sign as edSign, timingSafeEqual } from "crypto";
import { readFileSync } from "fs";
import { join } from "path";
import { Environment, SignedDataVerifier } from "@apple/app-store-server-library";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { defineSecret, defineString } from "firebase-functions/params";
import * as functionsV1 from "firebase-functions/v1";
import { onRequest } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();
const polarSecret = defineSecret("POLAR_WEBHOOK_SECRET");
/** Clave privada Ed25519 (PKCS8 en base64) con la que el servidor firma cada respuesta de `license`. La pública va en las apps. */
const signingKey = defineSecret("LICENSE_SIGNING_KEY");
/** Identificador numérico de la app en App Store Connect (App Information › Apple ID). Hace falta para verificar compras reales. */
const appleAppId = defineString("APPLE_APP_ID", { default: "" });

const BUNDLE_ID = "com.hotslot.app";
const APPLE_PRODUCT_ID = "com.hotslot.app.annual";

const TRIAL_DAYS = 30;
const GRACE_DAYS = 3;
const MAX_DEVICES = 3;
const DAY = 24 * 60 * 60 * 1000;

type Status =
  | "trial" | "active" | "grace" | "free"   // con acceso
  | "expired" | "deviceLimit" | "needsVerification"; // sin acceso

interface Device { name: string; lastSeen: number }

/** Suscripción de App Store guardada en `users/{uid}.apple`. */
interface AppleSub { originalTransactionId: string; expiresAt: number; environment: string; updatedAt: number }

const emailKey = (email: string) => email.trim().toLowerCase();

/** Estado de la suscripción guardado por el webhook de Polar (clave: email de compra). */
async function subscriptionAccess(email: string, now: number): Promise<{ status: Status; until: number } | null> {
  const snap = await db.collection("subscriptions").doc(emailKey(email)).get();
  if (!snap.exists) return null;
  const s = snap.data() as { status: string; renewsAt?: number; endsAt?: number; updatedAt?: number };
  if (s.status === "active" && (s.renewsAt ?? 0) + GRACE_DAYS * DAY > now) {
    // Si el renovo falló, la fecha pasa y entra en gracia.
    return (s.renewsAt ?? 0) > now ? { status: "active", until: s.renewsAt! } : { status: "grace", until: s.renewsAt! + GRACE_DAYS * DAY };
  }
  if (s.status === "cancelled" && (s.endsAt ?? 0) > now) return { status: "active", until: s.endsAt! };
  if (s.status === "past_due" && (s.updatedAt ?? 0) + GRACE_DAYS * DAY > now) return { status: "grace", until: s.updatedAt! + GRACE_DAYS * DAY };
  return null;
}

// ---- Suscripción de App Store (iPhone) -------------------------------------------------------

let appleRoots: Buffer[] | null = null;
const roots = () => (appleRoots ??= [readFileSync(join(__dirname, "../certs/AppleRootCA-G3.cer"))]);

/** Verificadores de Apple: producción (si se configuró APPLE_APP_ID) y sandbox (TestFlight y pruebas). */
function appleVerifiers(): SignedDataVerifier[] {
  const list: SignedDataVerifier[] = [];
  const id = Number(appleAppId.value());
  if (id > 0) list.push(new SignedDataVerifier(roots(), true, Environment.PRODUCTION, BUNDLE_ID, id));
  list.push(new SignedDataVerifier(roots(), true, Environment.SANDBOX, BUNDLE_ID));
  return list;
}

/** Mismo cálculo que `SubscriptionService.accountToken(for:)` en la app: liga la compra con la cuenta de Slots. */
function appAccountToken(uid: string): string {
  const b = createHash("sha256").update(`slots.${uid}`).digest().subarray(0, 16).toString("hex");
  return `${b.slice(0, 8)}-${b.slice(8, 12)}-${b.slice(12, 16)}-${b.slice(16, 20)}-${b.slice(20)}`;
}

/** Verifica una transacción firmada por Apple y la registra en la cuenta. Devuelve false si no vale. */
async function registerAppleTransaction(uid: string, signed: string): Promise<boolean> {
  for (const verifier of appleVerifiers()) {
    try {
      const t = await verifier.verifyAndDecodeTransaction(signed);
      if (t.productId !== APPLE_PRODUCT_ID || !t.originalTransactionId || !t.expiresDate) return false;
      // Si la compra se hizo con otra cuenta de Slots, no se registra en esta.
      if (t.appAccountToken && t.appAccountToken.toLowerCase() !== appAccountToken(uid)) return false;
      const owner = await db.collection("appleTransactions").doc(t.originalTransactionId).get();
      if (owner.exists && owner.data()?.uid !== uid) return false;
      const expiresAt = t.revocationDate ? Math.min(t.revocationDate, t.expiresDate) : t.expiresDate;
      const apple: AppleSub = { originalTransactionId: t.originalTransactionId, expiresAt, environment: String(t.environment ?? ""), updatedAt: Date.now() };
      await db.collection("appleTransactions").doc(t.originalTransactionId).set({ uid }, { merge: true });
      await db.collection("users").doc(uid).set({ apple }, { merge: true });
      return true;
    } catch {
      // Prueba con el siguiente entorno.
    }
  }
  return false;
}

function appleAccess(apple: AppleSub | undefined, now: number): { status: Status; until: number } | null {
  if (!apple?.expiresAt) return null;
  if (apple.expiresAt > now) return { status: "active", until: apple.expiresAt };
  if (apple.expiresAt + GRACE_DAYS * DAY > now) return { status: "grace", until: apple.expiresAt + GRACE_DAYS * DAY };
  return null;
}


/** Texto que se firma: lo arma igual el cliente para verificar. `until` vacío = 0. */
export const signedText = (uid: string, deviceId: string, status: string, until: number, now: number, nonce: string) =>
  `slots-license-v1|${uid}|${deviceId}|${status}|${until}|${now}|${nonce}`;

/** Agrega `uid`, `sig` y `nonce` a la respuesta: sin la firma, una app no puede inventar ni editar el estado. */
function signedReply(key: string, uid: string, deviceId: string, nonce: string, body: { status: string; until?: number; now: number }) {
  const text = signedText(uid, deviceId, body.status, body.until ?? 0, body.now, nonce);
  const sig = edSign(null, Buffer.from(text), createPrivateKey({ key: Buffer.from(key.trim(), "base64"), format: "der", type: "pkcs8" })).toString("base64");
  return { ...body, uid, nonce, sig };
}

/** Vencimiento opcional de la lista gratis: número (ms) o Timestamp de Firestore. Sin campo = no vence. */
function allowUntil(data: Record<string, unknown> | undefined): number | undefined {
  const raw = data?.until ?? data?.expiresAt;
  if (raw === undefined || raw === null) return undefined;
  return typeof raw === "number" ? raw : (raw as { toMillis: () => number }).toMillis();
}

function allowActive(data: Record<string, unknown> | undefined, now: number): boolean {
  if (!data) return false;
  const raw = data.until ?? data.expiresAt;
  if (raw === undefined || raw === null) return true;
  const ms = typeof raw === "number" ? raw : typeof (raw as { toMillis?: () => number }).toMillis === "function" ? (raw as { toMillis: () => number }).toMillis() : NaN;
  return Number.isFinite(ms) ? ms > now : false;
}

/**
 * POST /license  (Authorization: Bearer <ID token de Firebase>)
 * body: { action: "check" | "removeDevice", deviceId, deviceName?, removeId? }
 */
export const license = onRequest({ region: "us-central1", cors: false, secrets: [signingKey] }, async (req, res) => {
  try {
    const header = req.get("Authorization") ?? "";
    if (req.method !== "POST" || !header.startsWith("Bearer ")) { res.status(401).json({ error: "unauthorized" }); return; }
    const decoded = await getAuth().verifyIdToken(header.slice(7));
    const user = await getAuth().getUser(decoded.uid);
    const { action = "check", deviceId, deviceName, removeId, hardwareId, appleTransaction, nonce: rawNonce } = req.body ?? {};
    const nonce = typeof rawNonce === "string" ? rawNonce.slice(0, 64) : "";
    if (typeof deviceId !== "string" || deviceId.length < 8) { res.status(400).json({ error: "bad-request" }); return; }

    const ref = db.collection("users").doc(user.uid);
    const now = Date.now();
    const send = (body: { status: string; until?: number; now: number; [k: string]: unknown }): void =>
      void res.json({ ...body, ...signedReply(signingKey.value(), user.uid, deviceId, nonce, body) });

    if (action === "removeDevice" && typeof removeId === "string") {
      await ref.set({ devices: { [removeId]: FieldValue.delete() } }, { merge: true });
    }

    // Compra hecha en el iPhone: se verifica con Apple y queda en la cuenta (vale también en el Mac).
    if (typeof appleTransaction === "string" && appleTransaction.length > 0) {
      await registerAppleTransaction(user.uid, appleTransaction);
    }

    const doc = (await ref.get()).data() as { devices?: Record<string, Device>; apple?: AppleSub } | undefined;
    const devices: Record<string, Device> = { ...(doc?.devices ?? {}) };
    const email = user.email ?? "";

    const isPassword = user.providerData.every((p) => p.providerId === "password");
    // La prueba cuenta desde lo más viejo entre la cuenta y la primera vez que se vio este Mac: crear otra cuenta no la reinicia.
    let trialStart = new Date(user.metadata.creationTime).getTime();
    if (typeof hardwareId === "string" && /^[0-9a-f]{64}$/.test(hardwareId)) {
      const hwRef = db.collection("hardware").doc(hardwareId);
      const hw = await hwRef.get();
      const firstSeen = hw.exists ? Number((hw.data() as { firstSeen?: number }).firstSeen ?? now) : now;
      await hwRef.set({ firstSeen, uids: FieldValue.arrayUnion(user.uid), lastSeen: now }, { merge: true });
      trialStart = Math.min(trialStart, firstSeen);
    }
    const trialEndsAt = trialStart + TRIAL_DAYS * DAY;
    const listed = () => Object.entries(devices).map(([id, d]) => ({ id, name: d.name, lastSeen: d.lastSeen, current: id === deviceId }));

    if (isPassword && !user.emailVerified) {
      send({ status: "needsVerification", trialEndsAt, devices: listed(), now }); return;
    }

    if (!devices[deviceId] && Object.keys(devices).length >= MAX_DEVICES) {
      send({ status: "deviceLimit", trialEndsAt, devices: listed(), now }); return;
    }
    devices[deviceId] = { name: String(deviceName ?? "Mac").slice(0, 60), lastSeen: now };
    await ref.set({ devices: { [deviceId]: devices[deviceId] }, email }, { merge: true });

    // 1) Acceso gratis por lista (verificada por email, sin vencimiento).
    if (email && (user.emailVerified || !isPassword)) {
      const allow = await db.collection("allowlist").doc(emailKey(email)).get();
      if (allowActive(allow.data(), now)) { send({ status: "free", until: allowUntil(allow.data()), devices: listed(), now }); return; }
    }
    // 2) Suscripción vigente (vale en Mac y iPhone, se pague donde se pague).
    const sub = email ? await subscriptionAccess(email, now) : null;
    if (sub) { send({ status: sub.status, until: sub.until, devices: listed(), now }); return; }
    // 2b) Suscripción de App Store (iPhone), guardada en la cuenta.
    const apple = appleAccess(doc?.apple, now);
    if (apple) { send({ status: apple.status, until: apple.until, devices: listed(), now }); return; }
    // 3) Prueba desde la creación de la cuenta, con hora del servidor.
    if (trialEndsAt > now) { send({ status: "trial", until: trialEndsAt, trialEndsAt, devices: listed(), now }); return; }
    send({ status: "expired", trialEndsAt, devices: listed(), now });
  } catch (error) {
    console.error(error);
    res.status(401).json({ error: "unauthorized" });
  }
});

/** Verifica la firma Standard Webhooks de Polar (secretos nuevos y antiguos). */
function validSignature(req: { get(name: string): string | undefined; rawBody: Buffer }, secret: string): boolean {
  const id = req.get("webhook-id") ?? "";
  const timestamp = req.get("webhook-timestamp") ?? "";
  const header = req.get("webhook-signature") ?? "";
  if (!id || !timestamp || !header) return false;
  if (Math.abs(Date.now() / 1000 - Number(timestamp)) > 300) return false;

  const keys = [Buffer.from(secret, "utf8")];
  if (secret.startsWith("whsec_")) keys.push(Buffer.from(secret.slice(6), "base64"));
  const signed = Buffer.concat([Buffer.from(`${id}.${timestamp}.`), req.rawBody]);
  const given = header.split(" ").map((part) => part.replace(/^v1,/, ""));
  return keys.some((key) => {
    const expected = Buffer.from(createHmac("sha256", key).update(signed).digest("base64"));
    return given.some((g) => {
      const candidate = Buffer.from(g);
      return candidate.length === expected.length && timingSafeEqual(candidate, expected);
    });
  });
}

/**
 * Webhook de Polar. Se suscribe solo a `subscription.updated` (incluye alta, renovación,
 * cancelación, pago fallido y fin). Guarda el estado por email de compra.
 */
export const polarWebhook = onRequest({ region: "us-central1", secrets: [polarSecret] }, async (req, res) => {
  if (!validSignature(req, polarSecret.value())) { res.status(403).send("bad signature"); return; }

  const event = req.body?.type as string | undefined;
  const sub = req.body?.data ?? {};
  const email = (sub.customer?.email ?? sub.user?.email) as string | undefined;
  if (!event?.startsWith("subscription.") || !email) { res.status(202).send("ignored"); return; }

  const modifiedAt = Date.parse(sub.modified_at ?? sub.created_at ?? "") || Date.now();
  const ref = db.collection("subscriptions").doc(emailKey(email));
  const previous = (await ref.get()).data() as { sourceAt?: number } | undefined;
  if (previous?.sourceAt && previous.sourceAt > modifiedAt) { res.status(202).send("stale"); return; }

  const periodEnd = sub.current_period_end ? Date.parse(sub.current_period_end) : null;
  const endedAt = sub.ends_at ?? sub.ended_at;
  let status: string;
  switch (sub.status) {
    case "active":
    case "trialing":
      status = sub.cancel_at_period_end ? "cancelled" : "active"; break; // cancelada pero vigente hasta el fin del período
    case "past_due":
      status = "past_due"; break;
    default:
      status = "expired"; // canceled | unpaid | incomplete*
  }

  await ref.set({
    status,
    renewsAt: periodEnd,
    endsAt: sub.cancel_at_period_end ? periodEnd : (endedAt ? Date.parse(endedAt) : null),
    updatedAt: Date.now(),
    sourceAt: modifiedAt,
    polarId: sub.id ?? null,
  }, { merge: true });
  res.status(202).send("ok");
});

/**
 * Notificaciones del servidor de App Store (versión 2): renovaciones, cancelaciones y reembolsos.
 * URL a cargar en App Store Connect › Información de la app › Notificaciones del servidor de App Store.
 */
export const appleNotifications = onRequest({ region: "us-central1" }, async (req, res) => {
  const signedPayload = req.body?.signedPayload;
  if (req.method !== "POST" || typeof signedPayload !== "string") { res.status(400).send("bad request"); return; }
  for (const verifier of appleVerifiers()) {
    try {
      const notification = await verifier.verifyAndDecodeNotification(signedPayload);
      const signedTransaction = notification.data?.signedTransactionInfo;
      if (!signedTransaction) { res.status(202).send("ignored"); return; }
      const t = await verifier.verifyAndDecodeTransaction(signedTransaction);
      if (t.productId !== APPLE_PRODUCT_ID || !t.originalTransactionId || !t.expiresDate) { res.status(202).send("ignored"); return; }
      const owner = await db.collection("appleTransactions").doc(t.originalTransactionId).get();
      const uid = owner.data()?.uid as string | undefined;
      if (!uid) { res.status(202).send("unknown"); return; } // todavía no la registró la app: lo hace al abrir
      const expiresAt = t.revocationDate ? Math.min(t.revocationDate, t.expiresDate) : t.expiresDate;
      const apple: AppleSub = { originalTransactionId: t.originalTransactionId, expiresAt, environment: String(t.environment ?? ""), updatedAt: Date.now() };
      await db.collection("users").doc(uid).set({ apple }, { merge: true });
      res.status(200).send("ok");
      return;
    } catch {
      // Prueba con el siguiente entorno.
    }
  }
  res.status(400).send("invalid");
});

/** Lista de espera de la landing (iPhone, Windows, Android). Guarda cada mail una sola vez. */
export const waitlist = onRequest({ region: "us-central1", cors: true }, async (req, res) => {
  if (req.method !== "POST") { res.status(405).json({ error: "method" }); return; }
  const body = req.body ?? {};
  const email = emailKey(String(body.email ?? ""));
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(email) || email.length > 200) { res.status(400).json({ error: "email" }); return; }
  const clip = (v: unknown, n: number) => (typeof v === "string" ? v.slice(0, n) : undefined);
  const id = createHash("sha256").update(email).digest("hex").slice(0, 32);
  const ref = db.collection("waitlist").doc(id);
  const first = !(await ref.get()).exists;
  const data: Record<string, unknown> = {
    email,
    equipo: clip(body.equipo, 40), rol: clip(body.rol, 60), uso: clip(body.uso, 500),
    idioma: clip(body.idioma, 5), origen: clip(body.origen, 60),
    updatedAt: Date.now(),
  };
  if (first) data.createdAt = Date.now();
  for (const k of Object.keys(data)) if (data[k] === undefined) delete data[k];
  await ref.set(data, { merge: true });
  res.status(200).json({ ok: true });
});

/** Al eliminar la cuenta se borran los dispositivos guardados y se desvincula el uid de la huella (la huella sola queda, sin datos personales, para que la prueba no se repita). */
export const cleanupDeletedUser = functionsV1.region("us-central1").auth.user().onDelete(async (user) => {
  await db.collection("users").doc(user.uid).delete();
  const hw = await db.collection("hardware").where("uids", "array-contains", user.uid).get();
  await Promise.all(hw.docs.map((d) => d.ref.update({ uids: FieldValue.arrayRemove(user.uid) })));
});
