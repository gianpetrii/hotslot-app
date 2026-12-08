# Privacidad y cumplimiento — Slots (iPhone)

## App Privacy — HAY QUE ACTUALIZARLA antes de enviar (cuenta con Firebase)
La respuesta anterior («Datos no recopilados») **ya no es correcta**: iOS ahora tiene cuenta (Firebase Auth) y compra (StoreKit). Respuestas a cargar en App Store Connect › Privacidad de la app:
- **Información de contacto › Dirección de correo electrónico:** se recopila. Uso: Funcionalidad de la app (cuenta y licencia). Vinculado a la identidad: sí. Sin seguimiento.
- **Información de contacto › Nombre:** se recopila solo si la persona lo carga en Ajustes › Cuenta (opcional). Mismo uso y vinculación.
- **Identificadores › ID de usuario:** se recopila (identificador de cuenta de Firebase y de dispositivo para contar los 3 dispositivos). Uso: Funcionalidad de la app. Vinculado: sí. Sin seguimiento.
- **Compras › Historial de compras:** no se recopila por nosotros (lo maneja Apple); el servidor solo guarda la fecha de vencimiento de la suscripción vinculada a la cuenta (cubierto por «ID de usuario»).
- **No se recopila:** slots, historial, fotos, portapapeles, ubicación, analíticas, publicidad. Los slots viven en el iCloud privado de la persona.
- **URL de la política:** https://hotslot-app.vercel.app/privacy.html. Debe mencionar: cuenta (Firebase/Google), email y método de acceso, ID de dispositivo, suscripción, iCloud, portapapeles solo cuando el usuario lo pide y cámara solo para «Tomar foto». (Lo actualizo en la etapa 6 de la lista.)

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
- Sin contenido generado por usuarios visible para otros ni chat. Hay una suscripción dentro de la app y, por la guía 5.1.1(v), se puede eliminar la cuenta desde Ajustes › Cuenta.
- **Accesibilidad:** la app tiene etiquetas de VoiceOver y respeta «Reducir movimiento». En App Store Connect hay una sección «App Accessibility»: completarla solo después de revisar VoiceOver en un iPhone.

## China continental (App Compliance)
- «Security Assessment» y «AI Generated Content» figuran «Missing Info»: solo aplican a China continental. Lo simple es **excluir ese país** de la disponibilidad.
