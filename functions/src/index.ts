import { createHmac, timingSafeEqual } from "crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { defineSecret, defineString } from "firebase-functions/params";
import { onRequest } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();
const polarSecret = defineSecret("POLAR_WEBHOOK_SECRET");
const polarToken = defineSecret("POLAR_ACCESS_TOKEN");
const polarProductId = defineString("POLAR_PRODUCT_ID");
const polarServer = defineString("POLAR_SERVER", { default: "production" }); // "production" | "sandbox"

const TRIAL_DAYS = 30;
const GRACE_DAYS = 3;
const MAX_DEVICES = 3;
const DAY = 24 * 60 * 60 * 1000;

type Status =
  | "trial" | "active" | "grace" | "free"   // con acceso
  | "expired" | "deviceLimit" | "needsVerification"; // sin acceso

interface Device { name: string; lastSeen: number }

const emailKey = (email: string) => email.trim().toLowerCase();

/**
 * Estado de la suscripción guardado por el webhook de Polar.
 * Se busca primero por uid de Firebase (clave: external_customer_id) y después por email de compra.
 */
async function subscriptionAccess(uid: string, email: string, now: number): Promise<{ status: Status; until: number } | null> {
  const keys = [uid, ...(email ? [emailKey(email)] : [])];
  for (const key of keys) {
    const snap = await db.collection("subscriptions").doc(key).get();
    if (!snap.exists) continue;
    const access = accessFrom(snap.data() as SubscriptionDoc, now);
    if (access) return access;
  }
  return null;
}

interface SubscriptionDoc { status: string; renewsAt?: number; endsAt?: number; updatedAt?: number }

function accessFrom(s: SubscriptionDoc, now: number): { status: Status; until: number } | null {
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
    const { action = "check", deviceId, deviceName, removeId } = req.body ?? {};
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
    const trialEndsAt = new Date(user.metadata.creationTime).getTime() + TRIAL_DAYS * DAY;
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
    const sub = await subscriptionAccess(user.uid, email, now);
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

  const uid = (sub.customer?.external_id as string | undefined) || undefined;
  const modifiedAt = Date.parse(sub.modified_at ?? sub.created_at ?? "") || Date.now();
  const refs = [db.collection("subscriptions").doc(emailKey(email)), ...(uid ? [db.collection("subscriptions").doc(uid)] : [])];
  const previous = (await refs[0].get()).data() as { sourceAt?: number } | undefined;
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

  const data = {
    status,
    renewsAt: periodEnd,
    endsAt: sub.cancel_at_period_end ? periodEnd : (endedAt ? Date.parse(endedAt) : null),
    updatedAt: Date.now(),
    sourceAt: modifiedAt,
    polarId: sub.id ?? null,
    email: emailKey(email),
  };
  await Promise.all(refs.map((ref) => ref.set(data, { merge: true })));
  res.status(202).send("ok");
});

// ---------- Cobro: checkout y portal de Polar, atados al uid de la cuenta ----------

const polarApi = () => (polarServer.value() === "sandbox" ? "https://sandbox-api.polar.sh/v1" : "https://api.polar.sh/v1");

async function polarPost(path: string, body: unknown): Promise<{ ok: boolean; status: number; json: Record<string, unknown> }> {
  const response = await fetch(`${polarApi()}${path}`, {
    method: "POST",
    headers: { Authorization: `Bearer ${polarToken.value()}`, "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const json = (await response.json().catch(() => ({}))) as Record<string, unknown>;
  return { ok: response.ok, status: response.status, json };
}

/** Verifica el ID token de Firebase y devuelve el usuario, o responde 401. */
async function authenticate(req: { method: string; get(name: string): string | undefined }, res: { status(code: number): { json(body: unknown): void } }) {
  const header = req.get("Authorization") ?? "";
  if (req.method !== "POST" || !header.startsWith("Bearer ")) { res.status(401).json({ error: "unauthorized" }); return null; }
  try {
    const decoded = await getAuth().verifyIdToken(header.slice(7));
    return await getAuth().getUser(decoded.uid);
  } catch {
    res.status(401).json({ error: "unauthorized" }); return null;
  }
}

/**
 * POST /checkout  (Authorization: Bearer <ID token>)  →  { url }
 * Crea la sesión de pago de la suscripción anual con external_customer_id = uid, así el
 * acceso queda ligado a la cuenta aunque se pague con otro email.
 */
export const checkout = onRequest({ region: "us-central1", cors: false, secrets: [polarToken] }, async (req, res) => {
  const user = await authenticate(req, res);
  if (!user) return;
  try {
    const email = user.email ?? "";
    if (!email || (!user.emailVerified && user.providerData.every((p) => p.providerId === "password"))) {
      res.status(403).json({ error: "needsVerification" }); return;
    }
    const result = await polarPost("/checkouts/", {
      products: [polarProductId.value()],
      external_customer_id: user.uid,
      customer_email: email,
    });
    const url = result.json.url;
    if (!result.ok || typeof url !== "string") { console.error("polar checkout", result.status, result.json); res.status(502).json({ error: "polar" }); return; }
    res.json({ url });
  } catch (error) {
    console.error(error);
    res.status(500).json({ error: "internal" });
  }
});

/**
 * POST /portal  (Authorization: Bearer <ID token>)  →  { url }
 * Portal de cliente de Polar (cancelar, cambiar tarjeta, ver facturas).
 * 404 si esa cuenta todavía no pagó nada (no existe como cliente en Polar).
 */
export const portal = onRequest({ region: "us-central1", cors: false, secrets: [polarToken] }, async (req, res) => {
  const user = await authenticate(req, res);
  if (!user) return;
  try {
    const result = await polarPost("/customer-sessions/", { external_customer_id: user.uid });
    const url = result.json.customer_portal_url;
    if (result.status === 404 || result.status === 422) { res.status(404).json({ error: "no-customer" }); return; }
    if (!result.ok || typeof url !== "string") { console.error("polar portal", result.status, result.json); res.status(502).json({ error: "polar" }); return; }
    res.json({ url });
  } catch (error) {
    console.error(error);
    res.status(500).json({ error: "internal" });
  }
});
