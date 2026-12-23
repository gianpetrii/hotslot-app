// Pruebas del backend de licencias contra el emulador (Auth + Firestore + Functions).
// Correr desde la raíz del repo:  npm --prefix functions run test:emulator
import assert from "node:assert/strict";
import { createHmac, createPublicKey, verify, randomUUID } from "node:crypto";
import { readFileSync } from "node:fs";
import test from "node:test";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";

process.env.FIREBASE_AUTH_EMULATOR_HOST ??= "127.0.0.1:9099";
process.env.FIRESTORE_EMULATOR_HOST ??= "127.0.0.1:8080";
initializeApp({ projectId: "demo-slots" });
const auth = getAuth();
const db = getFirestore();

const BASE = "http://127.0.0.1:5001/demo-slots/us-central1";
const DAY = 86_400_000;
const secrets = Object.fromEntries(readFileSync(new URL("../.secret.local", import.meta.url), "utf8").trim().split("\n").map((l) => [l.slice(0, l.indexOf("=")), l.slice(l.indexOf("=") + 1)]));
// Clave pública de prueba: se deriva de la privada de prueba (la de producción nunca se usa acá).
import { createPrivateKey } from "node:crypto";
const publicKey = createPublicKey(createPrivateKey({ key: Buffer.from(secrets.LICENSE_SIGNING_KEY, "base64"), format: "der", type: "pkcs8" }));

const signedText = (uid, deviceId, status, until, now, nonce) => `slots-license-v1|${uid}|${deviceId}|${status}|${until}|${now}|${nonce}`;
const validSig = (r, deviceId, nonce, overrides = {}) =>
  verify(null, Buffer.from(signedText(overrides.uid ?? r.uid, overrides.deviceId ?? deviceId, overrides.status ?? r.status, overrides.until ?? r.until ?? 0, overrides.now ?? r.now, overrides.nonce ?? nonce)), publicKey, Buffer.from(r.sig, "base64"));

const hw = () => [...Array(64)].map(() => "0123456789abcdef"[Math.floor(Math.random() * 16)]).join("");
const email = (tag) => `${tag}-${randomUUID().slice(0, 8)}@test.slots`;

/** Crea una cuenta con la antigüedad pedida; devuelve su ID token. */
async function account({ ageDays = 0, verified = true, provider = "password", mail = email("u") } = {}) {
  const uid = randomUUID().replaceAll("-", "").slice(0, 24);
  const imp = {
    uid, email: mail, emailVerified: verified,
    metadata: { creationTime: new Date(Date.now() - ageDays * DAY).toUTCString() },
  };
  if (provider !== "password") imp.providerData = [{ providerId: provider, uid: `${provider}-${uid}`, email: mail }];
  else imp.providerData = [{ providerId: "password", uid: mail, email: mail }];
  const res = await auth.importUsers([imp]);
  assert.equal(res.failureCount, 0, JSON.stringify(res.errors));
  const custom = await auth.createCustomToken(uid);
  const r = await fetch("http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=fake", {
    method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ token: custom, returnSecureToken: true }),
  });
  const { idToken } = await r.json();
  return { uid, email: mail, token: idToken };
}

async function check(acc, { deviceId = "device-" + randomUUID().slice(0, 8), hardwareId, action = "check", removeId, nonce = randomUUID() } = {}) {
  const r = await fetch(`${BASE}/license`, {
    method: "POST",
    headers: { authorization: `Bearer ${acc.token}`, "content-type": "application/json" },
    body: JSON.stringify({ action, deviceId, deviceName: "Mac de prueba", hardwareId, removeId, nonce }),
  });
  const body = await r.json().catch(() => ({}));
  return { http: r.status, body, deviceId, nonce };
}

const setSub = (mail, data) => db.collection("subscriptions").doc(mail.toLowerCase()).set(data);

test("prueba: cuenta nueva verificada → trial con firma válida", async () => {
  const a = await account();
  const { body, deviceId, nonce } = await check(a);
  assert.equal(body.status, "trial");
  assert.ok(body.until > Date.now() + 29 * DAY);
  assert.equal(body.uid, a.uid);
  assert.equal(body.nonce, nonce);
  assert.ok(validSig(body, deviceId, nonce), "la firma debe verificar");
});

test("firma: cualquier campo adulterado la invalida", async () => {
  const a = await account();
  const { body, deviceId, nonce } = await check(a);
  assert.ok(validSig(body, deviceId, nonce));
  assert.ok(!validSig(body, deviceId, nonce, { status: "active" }), "status editado");
  assert.ok(!validSig(body, deviceId, nonce, { until: body.until + 365 * DAY }), "vencimiento editado");
  assert.ok(!validSig(body, deviceId, nonce, { now: body.now + 365 * DAY }), "hora editada");
  assert.ok(!validSig(body, deviceId, nonce, { uid: "otraCuenta" }), "cuenta distinta");
  assert.ok(!validSig(body, "otro-dispositivo", nonce), "dispositivo distinto");
  assert.ok(!validSig(body, deviceId, "otro-nonce"), "nonce distinto (respuesta repetida)");
});

test("sin token, con token falso o por GET → 401", async () => {
  const noAuth = await fetch(`${BASE}/license`, { method: "POST", headers: { "content-type": "application/json" }, body: "{}" });
  assert.equal(noAuth.status, 401);
  const fake = await check({ token: "abc.def.ghi" });
  assert.equal(fake.http, 401);
  const get = await fetch(`${BASE}/license`, { method: "GET" });
  assert.equal(get.status, 401);
});

test("deviceId inválido → 400", async () => {
  const a = await account();
  const { http } = await check(a, { deviceId: "x" });
  assert.equal(http, 400);
});

test("prueba vencida (cuenta de 40 días) → expired", async () => {
  const a = await account({ ageDays: 40 });
  const { body } = await check(a);
  assert.equal(body.status, "expired");
});

test("prueba justo antes y justo después del día 30", async () => {
  const dentro = await account({ ageDays: 29.9 });
  assert.equal((await check(dentro)).body.status, "trial");
  const fuera = await account({ ageDays: 30.1 });
  assert.equal((await check(fuera)).body.status, "expired");
});

test("la prueba no se reinicia creando otra cuenta en el mismo Mac (hardwareId)", async () => {
  const h = hw();
  await db.collection("hardware").doc(h).set({ firstSeen: Date.now() - 40 * DAY, uids: [], lastSeen: Date.now() - 40 * DAY });
  const nueva = await account({ ageDays: 0 });
  const { body } = await check(nueva, { hardwareId: h });
  assert.equal(body.status, "expired", "cuenta nueva en un Mac que ya usó la prueba");
  const otroMac = await account({ ageDays: 0 });
  assert.equal((await check(otroMac, { hardwareId: hw() })).body.status, "trial");
});

test("hardwareId mal formado se ignora (no rompe ni reinicia)", async () => {
  const a = await account({ ageDays: 40 });
  const { body } = await check(a, { hardwareId: "no-es-un-hash" });
  assert.equal(body.status, "expired");
});

test("email con contraseña sin verificar → needsVerification (incluso con suscripción o lista)", async () => {
  const a = await account({ verified: false });
  await setSub(a.email, { status: "active", renewsAt: Date.now() + 30 * DAY, updatedAt: Date.now() });
  await db.collection("allowlist").doc(a.email).set({ note: "x" });
  assert.equal((await check(a)).body.status, "needsVerification");
});

test("cuenta de Google/Apple (sin contraseña) no necesita verificar", async () => {
  const a = await account({ verified: false, provider: "google.com" });
  assert.equal((await check(a)).body.status, "trial");
});

test("límite de 3 dispositivos y liberar uno", async () => {
  const a = await account();
  const ids = ["disp-aaaa1111", "disp-bbbb2222", "disp-cccc3333"];
  for (const id of ids) assert.equal((await check(a, { deviceId: id })).body.status, "trial");
  const cuarto = await check(a, { deviceId: "disp-dddd4444" });
  assert.equal(cuarto.body.status, "deviceLimit");
  assert.ok(validSig(cuarto.body, "disp-dddd4444", cuarto.nonce), "también se firma el estado sin acceso");
  assert.equal((await check(a, { deviceId: ids[0] })).body.status, "trial", "uno ya registrado sigue entrando");
  const quitar = await check(a, { deviceId: ids[1], action: "removeDevice", removeId: ids[2] });
  assert.equal(quitar.body.devices.length, 2);
  assert.equal((await check(a, { deviceId: "disp-dddd4444" })).body.status, "trial");
});

test("suscripción activa → active hasta la renovación", async () => {
  const a = await account({ ageDays: 400 });
  const renews = Date.now() + 200 * DAY;
  await setSub(a.email, { status: "active", renewsAt: renews, updatedAt: Date.now() });
  const { body } = await check(a);
  assert.equal(body.status, "active");
  assert.equal(body.until, renews);
});

test("suscripción: renovación vencida hace 1 día → grace; hace 5 días → expired", async () => {
  const g = await account({ ageDays: 400 });
  await setSub(g.email, { status: "active", renewsAt: Date.now() - 1 * DAY, updatedAt: Date.now() });
  assert.equal((await check(g)).body.status, "grace");
  const e = await account({ ageDays: 400 });
  await setSub(e.email, { status: "active", renewsAt: Date.now() - 5 * DAY, updatedAt: Date.now() });
  assert.equal((await check(e)).body.status, "expired");
});

test("suscripción cancelada: sigue activa hasta el fin del período y después vence", async () => {
  const vigente = await account({ ageDays: 400 });
  const ends = Date.now() + 10 * DAY;
  await setSub(vigente.email, { status: "cancelled", endsAt: ends, updatedAt: Date.now() });
  const r = await check(vigente);
  assert.equal(r.body.status, "active");
  assert.equal(r.body.until, ends);
  const vencida = await account({ ageDays: 400 });
  await setSub(vencida.email, { status: "cancelled", endsAt: Date.now() - DAY, updatedAt: Date.now() });
  assert.equal((await check(vencida)).body.status, "expired");
});

test("suscripción past_due: gracia de 3 días desde el aviso", async () => {
  const reciente = await account({ ageDays: 400 });
  await setSub(reciente.email, { status: "past_due", updatedAt: Date.now() - 1 * DAY });
  assert.equal((await check(reciente)).body.status, "grace");
  const vieja = await account({ ageDays: 400 });
  await setSub(vieja.email, { status: "past_due", updatedAt: Date.now() - 4 * DAY });
  assert.equal((await check(vieja)).body.status, "expired");
});

test("suscripción expirada/inexistente con prueba vencida → expired", async () => {
  const a = await account({ ageDays: 400 });
  await setSub(a.email, { status: "expired", updatedAt: Date.now() });
  assert.equal((await check(a)).body.status, "expired");
});

test("la suscripción vale en otro dispositivo de la misma cuenta (otra plataforma)", async () => {
  const a = await account({ ageDays: 400 });
  await setSub(a.email, { status: "active", renewsAt: Date.now() + 100 * DAY, updatedAt: Date.now() });
  assert.equal((await check(a, { deviceId: "mac-aaaa1111" })).body.status, "active");
  assert.equal((await check(a, { deviceId: "ios-bbbb2222" })).body.status, "active");
});

test("lista gratis: sin vencimiento → free", async () => {
  const a = await account({ ageDays: 400 });
  await db.collection("allowlist").doc(a.email).set({ note: "influencer" });
  assert.equal((await check(a)).body.status, "free");
});

test("lista gratis: el email se compara en minúsculas", async () => {
  const mail = `Mixed-${randomUUID().slice(0, 6)}@Test.Slots`;
  const a = await account({ ageDays: 400, mail });
  await db.collection("allowlist").doc(mail.toLowerCase()).set({});
  assert.equal((await check(a)).body.status, "free");
});

test("lista gratis con vencimiento: vigente → free con until; vencida → expired", async () => {
  const vigente = await account({ ageDays: 400 });
  const until = Date.now() + 60 * DAY;
  await db.collection("allowlist").doc(vigente.email).set({ until });
  const r = await check(vigente);
  assert.equal(r.body.status, "free");
  assert.equal(r.body.until, until);
  assert.ok(validSig(r.body, r.deviceId, r.nonce));
  const vencida = await account({ ageDays: 400 });
  await db.collection("allowlist").doc(vencida.email).set({ until: Date.now() - DAY });
  assert.equal((await check(vencida)).body.status, "expired");
});

test("lista gratis con vencimiento como Timestamp de Firestore", async () => {
  const { Timestamp } = await import("firebase-admin/firestore");
  const a = await account({ ageDays: 400 });
  await db.collection("allowlist").doc(a.email).set({ until: Timestamp.fromMillis(Date.now() + 5 * DAY) });
  assert.equal((await check(a)).body.status, "free");
  const b = await account({ ageDays: 400 });
  await db.collection("allowlist").doc(b.email).set({ until: Timestamp.fromMillis(Date.now() - 5 * DAY) });
  assert.equal((await check(b)).body.status, "expired");
});

test("lista gratis vencida pero con suscripción activa → active", async () => {
  const a = await account({ ageDays: 400 });
  await db.collection("allowlist").doc(a.email).set({ until: Date.now() - DAY });
  await setSub(a.email, { status: "active", renewsAt: Date.now() + 100 * DAY, updatedAt: Date.now() });
  assert.equal((await check(a)).body.status, "active");
});

test("lista gratis: el campo sin sentido (texto) no regala acceso", async () => {
  const a = await account({ ageDays: 400 });
  await db.collection("allowlist").doc(a.email).set({ until: "nunca" });
  assert.equal((await check(a)).body.status, "expired");
});

// ---- Webhook de Polar ----

const webhookSecret = Buffer.from(secrets.POLAR_WEBHOOK_SECRET.slice(6), "base64");
async function webhook(payload, { secret = webhookSecret, ts = Math.floor(Date.now() / 1000), id = "msg_" + randomUUID() } = {}) {
  const raw = JSON.stringify(payload);
  const sig = createHmac("sha256", secret).update(`${id}.${ts}.${raw}`).digest("base64");
  const r = await fetch(`${BASE}/polarWebhook`, {
    method: "POST",
    headers: { "content-type": "application/json", "webhook-id": id, "webhook-timestamp": String(ts), "webhook-signature": `v1,${sig}` },
    body: raw,
  });
  return r.status;
}
const polarSub = (mail, over = {}) => ({
  type: "subscription.updated",
  data: { id: "sub_" + randomUUID().slice(0, 6), status: "active", customer: { email: mail }, current_period_end: new Date(Date.now() + 365 * DAY).toISOString(), modified_at: new Date().toISOString(), ...over },
});

test("webhook: firma inválida, sin firma o vieja → 403", async () => {
  const mail = email("wh");
  assert.equal(await webhook(polarSub(mail), { secret: Buffer.from("otra-clave") }), 403);
  assert.equal(await webhook(polarSub(mail), { ts: Math.floor(Date.now() / 1000) - 3600 }), 403, "timestamp viejo (repetición)");
  const sinFirma = await fetch(`${BASE}/polarWebhook`, { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(polarSub(mail)) });
  assert.equal(sinFirma.status, 403);
  assert.equal((await db.collection("subscriptions").doc(mail).get()).exists, false, "nada se guarda sin firma válida");
});

test("webhook: alta → la cuenta pasa de expired a active", async () => {
  const a = await account({ ageDays: 400 });
  assert.equal((await check(a)).body.status, "expired");
  assert.equal(await webhook(polarSub(a.email)), 202);
  assert.equal((await check(a)).body.status, "active");
});

test("webhook: el email de compra se compara sin importar mayúsculas", async () => {
  const a = await account({ ageDays: 400 });
  assert.equal(await webhook(polarSub(a.email.toUpperCase())), 202);
  assert.equal((await check(a)).body.status, "active");
});

test("webhook: cancelación al fin del período → sigue activa hasta esa fecha", async () => {
  const a = await account({ ageDays: 400 });
  await webhook(polarSub(a.email, { cancel_at_period_end: true, current_period_end: new Date(Date.now() + 20 * DAY).toISOString() }));
  const { body } = await check(a);
  assert.equal(body.status, "active");
  assert.ok(body.until < Date.now() + 21 * DAY);
});

test("webhook: pago fallido → gracia; fin de suscripción → expired", async () => {
  const a = await account({ ageDays: 400 });
  await webhook(polarSub(a.email, { status: "past_due" }));
  assert.equal((await check(a)).body.status, "grace");
  await webhook(polarSub(a.email, { status: "canceled", modified_at: new Date(Date.now() + 1000).toISOString() }));
  assert.equal((await check(a)).body.status, "expired");
});

test("webhook: un evento viejo no pisa a uno más nuevo (orden inverso)", async () => {
  const a = await account({ ageDays: 400 });
  const nuevo = new Date(Date.now() + 5000).toISOString();
  const viejo = new Date(Date.now() - 5000).toISOString();
  await webhook(polarSub(a.email, { status: "canceled", modified_at: nuevo }));
  assert.equal(await webhook(polarSub(a.email, { status: "active", modified_at: viejo })), 202);
  assert.equal((await check(a)).body.status, "expired", "el evento viejo se ignora");
});

test("webhook: eventos que no son de suscripción o sin email se ignoran", async () => {
  assert.equal(await webhook({ type: "order.created", data: { customer: { email: email("o") } } }), 202);
  assert.equal(await webhook({ type: "subscription.updated", data: { status: "active" } }), 202);
});

// ---- Otros ----

test("transacción de App Store inválida no da acceso ni rompe", async () => {
  const a = await account({ ageDays: 400 });
  const r = await fetch(`${BASE}/license`, {
    method: "POST", headers: { authorization: `Bearer ${a.token}`, "content-type": "application/json" },
    body: JSON.stringify({ action: "check", deviceId: "device-appl0001", appleTransaction: "eyJhbGciOiJFUzI1NiJ9.e30.firma-falsa" }),
  });
  assert.equal((await r.json()).status, "expired");
});

test("borrar la cuenta limpia sus dispositivos y la huella conserva la fecha", async () => {
  const h = hw();
  const a = await account();
  await check(a, { hardwareId: h });
  const first = (await db.collection("hardware").doc(h).get()).data().firstSeen;
  await auth.deleteUser(a.uid);
  for (let i = 0; i < 20 && (await db.collection("users").doc(a.uid).get()).exists; i++) await new Promise((r) => setTimeout(r, 250));
  assert.equal((await db.collection("users").doc(a.uid).get()).exists, false);
  const hwDoc = (await db.collection("hardware").doc(h).get()).data();
  assert.equal(hwDoc.firstSeen, first);
  assert.ok(!hwDoc.uids.includes(a.uid));
});
