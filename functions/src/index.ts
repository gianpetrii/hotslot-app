import { createHash, createHmac, timingSafeEqual } from "crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { defineSecret } from "firebase-functions/params";
import * as functionsV1 from "firebase-functions/v1";
import { onRequest } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();
const polarSecret = defineSecret("POLAR_WEBHOOK_SECRET");

const TRIAL_DAYS = 30;
const GRACE_DAYS = 3;
const MAX_DEVICES = 3;
const DAY = 24 * 60 * 60 * 1000;

type Status =
  | "trial" | "active" | "grace" | "free"   // con acceso
  | "expired" | "deviceLimit" | "needsVerification"; // sin acceso

interface Device { name: string; lastSeen: number }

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

/**
 * POST /license  (Authorization: Bearer <ID token de Firebase>)
 * body: { action: "check" | "removeDevice", deviceId, deviceName?, removeId? }
 */
export const license = onRequest({ region: "us-central1", cors: false }, async (req, res) => {
  try {
    const header = req.get("Authorization") ?? "";
    if (req.method !== "POST" || !header.startsWith("Bearer ")) { res.status(401).json({ error: "unauthorized" }); return; }
    const decoded = await getAuth().verifyIdToken(header.slice(7));
    const user = await getAuth().getUser(decoded.uid);
    const { action = "check", deviceId, deviceName, removeId, hardwareId } = req.body ?? {};
    if (typeof deviceId !== "string" || deviceId.length < 8) { res.status(400).json({ error: "bad-request" }); return; }

    const ref = db.collection("users").doc(user.uid);
    const now = Date.now();

    if (action === "removeDevice" && typeof removeId === "string") {
      await ref.set({ devices: { [removeId]: FieldValue.delete() } }, { merge: true });
    }

    const doc = (await ref.get()).data() as { devices?: Record<string, Device> } | undefined;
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
      res.json({ status: "needsVerification", trialEndsAt, devices: listed(), now }); return;
    }

    if (!devices[deviceId] && Object.keys(devices).length >= MAX_DEVICES) {
      res.json({ status: "deviceLimit", trialEndsAt, devices: listed(), now }); return;
    }
    devices[deviceId] = { name: String(deviceName ?? "Mac").slice(0, 60), lastSeen: now };
    await ref.set({ devices: { [deviceId]: devices[deviceId] }, email }, { merge: true });

    // 1) Acceso gratis por lista (verificada por email, sin vencimiento).
    if (email && (user.emailVerified || !isPassword)) {
      const allow = await db.collection("allowlist").doc(emailKey(email)).get();
      if (allow.exists) { res.json({ status: "free", devices: listed(), now }); return; }
    }
    // 2) Suscripción vigente (vale en Mac y iPhone, se pague donde se pague).
    const sub = email ? await subscriptionAccess(email, now) : null;
    if (sub) { res.json({ status: sub.status, until: sub.until, devices: listed(), now }); return; }
    // 3) Prueba desde la creación de la cuenta, con hora del servidor.
    if (trialEndsAt > now) { res.json({ status: "trial", until: trialEndsAt, trialEndsAt, devices: listed(), now }); return; }
    res.json({ status: "expired", trialEndsAt, devices: listed(), now });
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
