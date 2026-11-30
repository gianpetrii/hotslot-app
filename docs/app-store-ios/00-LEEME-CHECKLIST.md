# Publicar Slots para iPhone en el App Store — checklist

Esta carpeta junta todo lo necesario. Los textos están en `01-textos-ficha.md`, el cumplimiento en `02-privacidad-y-cumplimiento.md` y las capturas en `capturas/`.

## Estado
- App creada en App Store Connect (ID 6816928664, bundle `com.hotslot.app`), con la plataforma iOS agregada.
- Builds subidos a TestFlight (1.0.0). **Antes de publicar hay que subir un build nuevo** con los últimos cambios.
- La política de privacidad y «App Privacy» ya están cargadas.

## Pasos
1. **Cerrar la validación** de la app en el iPhone (ver `BACKLOG.md`).
2. **Decidir precio y compra** (única, universal con el Mac). Hoy no hay StoreKit en la app.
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
