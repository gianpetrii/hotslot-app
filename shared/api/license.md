# Contrato de licencia (backend `functions/`)

Lo usan todas las apps. Implementación: `functions/src/index.ts`. Cliente Mac: `HotSlot/Account/LicenseService.swift`.

## Reglas de producto
- Login obligatorio. Prueba de **30 días** desde la creación de la cuenta (hora del servidor, compartida entre dispositivos).
- Después, suscripción anual **USD 9,99**. Una suscripción vale en todas las plataformas, se pague donde se pague.
- Sin acceso (prueba vencida o suscripción terminada): se bloquea todo, pero nunca se borran slots ni historial.
- Pago fallido en renovación: **3 días de gracia**.
- Máximo **3 dispositivos** por cuenta; se listan y se quitan desde Ajustes › Cuenta.
- Revalidar cada **7 días**; tolerancia sin internet **14 días**.
- Acceso gratis por lista (`allowlist/{email}`), solo con email verificado, sin vencimiento.
- Cuentas con contraseña deben verificar el email.
- Cobro: Polar (vendedor oficial). Webhook: `polarWebhook`. Ojo con las reglas de Apple para suscripciones en iPhone.

## Endpoint
`POST https://us-central1-slots-app-65932.cloudfunctions.net/license`
Header `Authorization: Bearer <ID token de Firebase>`.
Body: `{ "action": "check" | "removeDevice", "deviceId": string(>=8), "deviceName"?: string, "removeId"?: string }`

Respuesta: `{ status, until?, trialEndsAt?, devices: [{id, name, lastSeen, current}], now }`

`status`: `trial` · `active` · `grace` · `free` (con acceso) / `expired` · `deviceLimit` · `needsVerification` (sin acceso).

## Cobro (Polar)
- `POST /checkout` y `POST /portal` (mismo `Authorization: Bearer <ID token>`, body `{}`) devuelven `{ "url": string }`.
  - `checkout`: sesión de pago de la suscripción anual, ligada a la cuenta (`external_customer_id` = uid de Firebase). Abrir la URL en el navegador y revalidar al volver a la app.
  - `portal`: portal de cliente de Polar (cancelar, cambiar tarjeta, facturas). `404 {error:"no-customer"}` si la cuenta nunca pagó.
- El acceso se resuelve por uid y, como respaldo, por el email de compra. Una suscripción vale en todas las plataformas.

## Cambios
Agregar campos o estados nuevos es compatible; **cambiar o quitar** uno existente rompe apps ya publicadas: avisar en `shared/CHANGELOG.md` y mantener el viejo hasta que no queden versiones que lo usen.
