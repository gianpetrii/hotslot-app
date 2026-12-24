# Backend de licencias (Firebase Functions + Firestore)

- `license`: la app Mac (y luego iOS) consulta si la cuenta tiene acceso y registra el dispositivo (máx. 3).
- `polarWebhook`: Polar avisa altas, renovaciones, cancelaciones y pagos fallidos (evento `subscription.updated`, firma Standard Webhooks).

## Antes de desplegar
1. Plan Blaze con alerta de gasto en Firebase.
2. `cd functions && npm install`
3. `firebase functions:secrets:set LICENSE_SIGNING_KEY < ~/.config/slots/license-signing-key.b64` (clave privada Ed25519 con la que se firman las respuestas; su pública ya está en `HotSlot/Account/LicenseVerifier.swift` y en `shared/api/license.md`). Después `firebase functions:secrets:set POLAR_WEBHOOK_SECRET` (el secreto `whsec_…` que Polar muestra al crear el endpoint).
4. `firebase deploy --only functions,firestore:rules` (desde la raíz).
5. URL del webhook en Polar (Settings → Webhooks): `https://us-central1-slots-app-65932.cloudfunctions.net/polarWebhook`, formato Raw, solo el evento `subscription.updated`.
6. Lista de acceso gratis: crear documentos en la colección `allowlist` con id = email en minúsculas. Campo opcional `until` (número en milisegundos, o Timestamp) para que el acceso termine en esa fecha; sin `until` no vence. Campo libre `note` para recordar a quién le diste.
7. Poner `LicenseConfig.isEnforced = true` en la app Mac cuando todo esté probado.

## Pruebas
`npm --prefix functions run test:emulator` levanta Auth, Firestore y Functions en el emulador (proyecto de prueba `demo-slots`, nada toca producción) y corre `functions/test/license.test.mjs`: prueba, suscripción (activa, gracia, cancelada, pago fallido), lista gratis con y sin vencimiento, límite de dispositivos, webhook firmado y firma de las respuestas. Usa claves de prueba en `functions/.secret.local` (ignorado por git).
