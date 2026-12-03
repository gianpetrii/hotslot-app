# Backend de licencias (Firebase Functions + Firestore)

- `license`: la app Mac (y luego iOS) consulta si la cuenta tiene acceso y registra el dispositivo (máx. 3).
- `polarWebhook`: Polar avisa altas, renovaciones, cancelaciones y pagos fallidos (evento `subscription.updated`, firma Standard Webhooks).

- `checkout` / `portal`: devuelven la URL de pago y del portal de cliente de Polar para la cuenta que consulta (ver `shared/api/license.md`).

## Antes de desplegar
1. Plan Blaze con alerta de gasto en Firebase.
2. `cd functions && npm install`
3. `firebase functions:secrets:set POLAR_WEBHOOK_SECRET` (el secreto `whsec_…` que Polar muestra al crear el endpoint) y `firebase functions:secrets:set POLAR_ACCESS_TOKEN` (Organization Access Token de Polar con permisos de checkouts y customer sessions). En el deploy pide `POLAR_PRODUCT_ID` (id del producto anual de USD 9,99) y opcionalmente `POLAR_SERVER` (`production` por defecto, `sandbox` para probar).
4. `firebase deploy --only functions,firestore:rules` (desde la raíz).
5. URL del webhook en Polar (Settings → Webhooks): `https://us-central1-slots-app-65932.cloudfunctions.net/polarWebhook`, formato Raw, solo el evento `subscription.updated`.
6. Lista de acceso gratis: crear documentos en la colección `allowlist` con id = email en minúsculas (campo libre, p. ej. `note`).
7. Poner `LicenseConfig.isEnforced = true` en la app Mac cuando todo esté probado.
