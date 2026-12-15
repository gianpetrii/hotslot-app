# Publicar Slots para iPhone en el App Store — checklist

Esta carpeta junta todo lo necesario. Los textos están en `01-textos-ficha.md`, el cumplimiento en `02-privacidad-y-cumplimiento.md` y las capturas en `capturas/`.

## Estado
- App creada en App Store Connect (ID 6816928664, bundle `com.hotslot.app`), con la plataforma iOS agregada.
- Builds subidos a TestFlight (1.0.0). **Antes de publicar hay que subir un build nuevo** con los últimos cambios.
- La política de privacidad y «App Privacy» ya están cargadas.

## Pendientes tuyos (de a uno, en este orden)
Cuenta y licencia ya están en la app. Lo que falta depende de vos:
1. [ ] **Probar en el iPhone** login, Ajustes › Cuenta y licencia (ya instalada). Avisar si algo falla.
2. [~] **Producto de suscripción en App Store Connect**: creado el 2026-12-08 (grupo «Slots» 22680781, producto `com.hotslot.app.annual` ID 6844770556, 1 año, USD 9,99 base Estados Unidos, 175 países, nombre y descripción en español). **Falta:** captura de pantalla para la revisión (Ajustes › Cuenta con el botón «Suscribirme») y enviarlo a revisión junto con la versión de la app.
3. [x] **Contrato de apps de pago y datos bancarios/fiscales**: verificado el 2026-12-14, todo Activo (acuerdo de apps de pago, cuenta galicia-usd, W-8BEN). Queda «En revisión» el Reglamento de Servicios Digitales (UE).
4. [x] **Servidor desplegado** el 2026-12-14 (`firebase deploy --only functions`; `APPLE_APP_ID` en `functions/.env.slots-app-65932`). Incluye `appleNotifications`, `license` con `appleTransaction` y lo del chat de Mac.
5. [x] **URL de notificaciones de Apple** (cargada el 2026-12-14 en Producción y Sandbox) (App Store Connect › Información de la app › Notificaciones del servidor): `https://us-central1-slots-app-65932.cloudfunctions.net/appleNotifications`, versión 2, en Producción y Sandbox.
6. [ ] **Probar una compra en sandbox o TestFlight** (cuenta de prueba de App Store Connect).
7. [ ] **Producto y webhook de Polar** para Mac (ver `BACKLOG.md`).
8. [ ] **URL de soporte y copyright** de la ficha.
9. [x] **Política de privacidad y App Privacy** al día: política en `main` (Vercel) y App Privacy publicada el 2026-12-14 (nombre, email, ID de usuario, ID de dispositivo y compras; vinculados a la identidad, solo para funcionalidad, sin seguimiento).
10. [ ] **Subir el build final y enviar a revisión** (pasos de abajo).

## Pasos
1. **Cerrar la validación** de la app en el iPhone (ver `BACKLOG.md`).
2. **Compra:** suscripción anual USD 9,99 con StoreKit (ya está en la app; falta el producto y el servidor, ver arriba).
3. **Definir la URL de soporte** y el copyright.
4. **Subir el build final**, desde la carpeta del repo:
   - `xcodebuild -project HotSlot.xcodeproj -scheme SlotsIOS -destination 'generic/platform=iOS' -archivePath ~/Desktop/Slots.xcarchive -allowProvisioningUpdates archive`
   - `xcodebuild -exportArchive -archivePath ~/Desktop/Slots.xcarchive -exportOptionsPlist ~/Desktop/ExportOptions.plist -allowProvisioningUpdates`
   - Antes, subí el número de build (`CURRENT_PROJECT_VERSION` en `project.yml`, regenerar con `xcodegen generate`).
5. **Cargar la ficha** en App Store Connect > versión de iOS: pegar los textos, subir las capturas, elegir el build.
6. **Completar** «App Review Information», clasificación por edades, precio y disponibilidad.
7. **Verificar** que el esquema de CloudKit esté desplegado en Producción.
8. **Enviar a revisión.**

## Capturas (carpeta `capturas/`)
Tamaño **1320 × 2868 px**, el de iPhone de 6,9", que sirve para todas las pantallas de iPhone grandes. Se generaron en el simulador con datos de ejemplo.

| Archivo | Pantalla | Frase sugerida para el marco |
|---|---|---|
| `01-grilla.png` | Slots de una biblioteca | Tocá y copiá, sin escribir de nuevo |
| `02-modo-editar.png` | Modo Editar | Ordená y editá a tu manera |
| `03-historial.png` | Historial | Recuperá lo que copiaste |
| `04-nuevo-slot.png` | Nuevo slot | Texto, imágenes y archivos |
| `05-bienvenida.png` | Bienvenida | Una app simple desde el primer minuto |

Se pueden regenerar: en Debug, el argumento `-slotsScreenshotData` carga bibliotecas, slots e historial de ejemplo.
Pendiente: una captura con el **widget** y la **pantalla de bloqueo**, que hay que armar a mano en un iPhone o simulador.

## Después de publicar
- Coordinar con el lanzamiento de Slots para Mac.
- Revisar crashes y comentarios en TestFlight y App Store Connect.
