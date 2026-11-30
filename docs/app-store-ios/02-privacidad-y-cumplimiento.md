# Privacidad y cumplimiento — Slots (iPhone)

## App Privacy (ya publicada en App Store Connect)
- **Respuesta:** «Datos no recopilados» (Data Not Collected). Es correcta para iOS:
  - Los slots se guardan en el dispositivo y en el iCloud privado del usuario (CloudKit). El desarrollador no los recibe.
  - Sin analíticas ni telemetría en iOS, sin anuncios, sin SDK de terceros.
- **Si más adelante se agrega telemetría o cuentas con Firebase** en iOS, hay que **actualizar esta sección** y la política de privacidad antes de publicar esa versión.
- **URL de la política:** https://hotslot-app.vercel.app/privacy.html. Revisar que mencione iCloud, el portapapeles (solo cuando el usuario lo pide) y la cámara (solo para «Tomar foto»).

## Cifrado (Export Compliance)
- `ITSAppUsesNonExemptEncryption = NO` ya está en el proyecto: no hay que subir documentación. Usa solo el cifrado del sistema (HTTPS, CloudKit).

## Ley de Servicios Digitales de la UE (DSA)
- Declarado como **trader** en «Business». Mantener los datos de contacto actualizados: se muestran en la ficha de la UE.

## Permisos y capacidades de la app
| Qué | Para qué |
|---|---|
| iCloud / CloudKit (`iCloud.com.hotslot.app`) | Sincronizar slots con el Mac |
| Notificaciones push silenciosas (`remote-notification`) | Avisos de CloudKit para sincronizar |
| App Group (`group.com.hotslot.app`) | Compartir datos con widgets y atajos |
| Cámara (`NSCameraUsageDescription`) | Solo al elegir «Tomar foto» |
| Portapapeles | Solo cuando el usuario toca un botón para pegar o guardar |
| Esquema de URL `hotslot://` | Abrir la app desde un widget en una biblioteca |

## Contenido y accesibilidad
- Sin contenido generado por usuarios visible para otros, sin chat ni compras.
- **Accesibilidad:** la app tiene etiquetas de VoiceOver y respeta «Reducir movimiento». En App Store Connect hay una sección «App Accessibility»: completarla solo después de revisar VoiceOver en un iPhone.

## China continental (App Compliance)
- «Security Assessment» y «AI Generated Content» figuran «Missing Info»: solo aplican a China continental. Lo simple es **excluir ese país** de la disponibilidad.
