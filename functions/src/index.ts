import { createHmac, timingSafeEqual } from "crypto";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { defineSecret } from "firebase-functions/params";
import { onRequest } from "firebase-functions/v2/https";

initializeApp();
const db = getFirestore();
const lemonSecret = defineSecret("LEMON_WEBHOOK_SECRET");

const TRIAL_DAYS = 30;
const GRACE_DAYS = 3;
const MAX_DEVICES = 3;
const DAY = 24 * 60 * 60 * 1000;

type Status =
  | "trial" | "active" | "grace" | "free"   // con acceso
  | "expired" | "deviceLimit" | "needsVerification"; // sin acceso

interface Device { name: string; lastSeen: number }

const emailKey = (email: string) => email.trim().toLowerCase();

/** Estado de la suscripción guardado por el webhook de Lemon Squeezy (clave: email de compra). */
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

/** Webhook de Lemon Squeezy (suscripciones). Firma HMAC-SHA256 en X-Signature. */
export const lemonWebhook = onRequest({ region: "us-central1", secrets: [lemonSecret] }, async (req, res) => {
  const signature = req.get("X-Signature") ?? "";
  const expected = createHmac("sha256", lemonSecret.value()).update(req.rawBody).digest("hex");
  const a = Buffer.from(signature), b = Buffer.from(expected);
  if (a.length !== b.length || !timingSafeEqual(a, b)) { res.status(401).send("bad signature"); return; }

  const event = req.body?.meta?.event_name as string | undefined;
  const attrs = req.body?.data?.attributes ?? {};
  const email = attrs.user_email as string | undefined;
  if (!event?.startsWith("subscription_") || !email) { res.status(200).send("ignored"); return; }

  await db.collection("subscriptions").doc(emailKey(email)).set({
    status: attrs.status, // active | cancelled | past_due | expired | unpaid | paused
    renewsAt: attrs.renews_at ? Date.parse(attrs.renews_at) : null,
    endsAt: attrs.ends_at ? Date.parse(attrs.ends_at) : null,
    updatedAt: Date.now(),
    lemonId: req.body?.data?.id ?? null,
  }, { merge: true });
  res.status(200).send("ok");
});
