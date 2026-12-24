# Contrato de licencia (backend `functions/`)

Lo usan todas las apps. Implementación: `functions/src/index.ts`. Cliente Mac: `HotSlot/Account/LicenseService.swift`.

## Reglas de producto
- Login obligatorio. Prueba de **30 días** desde la creación de la cuenta (hora del servidor, compartida entre dispositivos).
- **La prueba no se reinicia con cuentas nuevas:** el servidor guarda la primera vez que vio cada dispositivo (`hardwareId`) y cuenta los 30 días desde lo más viejo entre la cuenta y el dispositivo.
- Después, suscripción anual **USD 9,99**. Una suscripción vale en todas las plataformas, se pague donde se pague.
- Sin acceso (prueba vencida o suscripción terminada): se bloquea todo, pero nunca se borran slots ni historial.
- Pago fallido en renovación: **3 días de gracia**.
- Máximo **3 dispositivos** por cuenta; se listan y se quitan desde Ajustes › Cuenta.
- Revalidar cada **7 días**; tolerancia sin internet **14 días**.
- Acceso gratis por lista (`allowlist/{email}`), solo con email verificado. Campo opcional `until` (milisegundos o Timestamp de Firestore): si está, el acceso gratis termina ahí; si falta, no vence. Un `until` que no sea fecha válida no da acceso.
- Cuentas con contraseña deben verificar el email.
- Cobro: Polar (vendedor oficial) en Mac, Windows y web; suscripción de App Store (StoreKit, producto `com.hotslot.app.annual`) en iPhone. Webhooks: `polarWebhook` y `appleNotifications`. El servidor unifica las dos fuentes: se paga donde se pague, vale en todas.

## Endpoint
`POST https://us-central1-slots-app-65932.cloudfunctions.net/license`
Header `Authorization: Bearer <ID token de Firebase>`.
Body: `{ "action": "check" | "removeDevice", "deviceId": string(>=8), "deviceName"?: string, "removeId"?: string, "hardwareId"?: string, "appleTransaction"?: string }`
`hardwareId`: hash SHA-256 en hex (64 caracteres) de un identificador estable del dispositivo (Mac: `IOPlatformUUID` con prefijo `slots-hw-v1:`). Opcional; cada plataforma usa el suyo (iOS: algo que sobreviva a reinstalar, como Keychain o DeviceCheck).
`appleTransaction` (solo iPhone): transacción firmada (JWS) de StoreKit; el servidor la verifica con Apple y la registra en la cuenta.

Body (opcional): `"nonce"`: texto aleatorio de la app (hasta 64 caracteres); el servidor lo devuelve firmado.

Respuesta: `{ status, until?, trialEndsAt?, devices: [{id, name, lastSeen, current}], now, uid, nonce, sig }`

## Respuesta firmada (obligatoria para dar acceso)
`sig` es una firma **Ed25519** (base64) del texto exacto
`slots-license-v1|<uid>|<deviceId>|<status>|<until o 0>|<now>|<nonce>`
(`until` y `now` como enteros en milisegundos). La clave pública (SPKI base64) que verifican las apps es:
`MCowBQYDK2VwAyEA2RW2zjzS9CT6ZgTo0zmHvB5uocJWr/oe5qkIoL67Xhg=`
Las apps **deben**:
1. Verificar la firma y que `uid`, `deviceId` y `nonce` sean los suyos antes de usar la respuesta; si no coincide, no cuenta.
2. Guardar en caché el comprobante firmado (no un estado suelto) y volver a verificar la firma al leer el caché: un caché editado se descarta.
3. Medir el tiempo con la hora firmada del servidor (`now`), no con el reloj local: si el reloj local está más de 5 minutos antes de `now`, es un reloj atrasado y no hay acceso hasta volver a conectarse.
4. Respetar la tolerancia sin conexión (14 días desde `now`) y terminar `trial` y `free` en su `until` aunque no haya conexión.
La clave privada vive solo en el secreto `LICENSE_SIGNING_KEY` de las funciones.

`status`: `trial` · `active` · `grace` · `free` (con acceso) / `expired` · `deviceLimit` · `needsVerification` (sin acceso).

## Cambios
Agregar campos o estados nuevos es compatible; **cambiar o quitar** uno existente rompe apps ya publicadas: avisar en `shared/CHANGELOG.md` y mantener el viejo hasta que no queden versiones que lo usen.
