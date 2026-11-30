# Backend de licencias (Firebase Functions + Firestore)

- `license`: la app Mac (y luego iOS) consulta si la cuenta tiene acceso y registra el dispositivo (máx. 3).
- `lemonWebhook`: Lemon Squeezy avisa altas, renovaciones, cancelaciones y pagos fallidos.

## Antes de desplegar
1. Plan Blaze con alerta de gasto en Firebase.
2. `cd functions && npm install`
3. `firebase functions:secrets:set LEMON_WEBHOOK_SECRET` (el mismo texto que pongas al crear el webhook en Lemon).
4. `firebase deploy --only functions,firestore:rules` (desde la raíz).
5. URL del webhook en Lemon: `https://us-central1-slots-app-65932.cloudfunctions.net/lemonWebhook`, eventos `subscription_*`.
6. Lista de acceso gratis: crear documentos en la colección `allowlist` con id = email en minúsculas (campo libre, p. ej. `note`).
7. Poner `LicenseConfig.isEnforced = true` en la app Mac cuando todo esté probado.
