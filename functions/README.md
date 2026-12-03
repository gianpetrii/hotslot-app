# Backend de licencias (Firebase Functions + Firestore)

- `license`: la app Mac (y luego iOS) consulta si la cuenta tiene acceso y registra el dispositivo (máx. 3).
- `polarWebhook`: Polar avisa altas, renovaciones, cancelaciones y pagos fallidos (evento `subscription.updated`, firma Standard Webhooks).

## Antes de desplegar
1. Plan Blaze con alerta de gasto en Firebase.
2. `cd functions && npm install`
3. `firebase functions:secrets:set POLAR_WEBHOOK_SECRET` (el secreto `whsec_…` que Polar muestra al crear el endpoint).
4. `firebase deploy --only functions,firestore:rules` (desde la raíz).
5. URL del webhook en Polar (Settings → Webhooks): `https://us-central1-slots-app-65932.cloudfunctions.net/polarWebhook`, formato Raw, solo el evento `subscription.updated`.
6. Lista de acceso gratis: crear documentos en la colección `allowlist` con id = email en minúsculas (campo libre, p. ej. `note`).
7. Poner `LicenseConfig.isEnforced = true` en la app Mac cuando todo esté probado.
