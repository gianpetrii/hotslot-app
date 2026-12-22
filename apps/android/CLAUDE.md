# Slots Android — reglas

Solo se toca `apps/android/`. Lo de otras plataformas o del backend va como tarea en `BACKLOG.md › Pendientes por plataforma`. `shared/` se edita siguiendo `shared/README.md`.

## Stack
Kotlin + Jetpack Compose (Material 3), minSdk 26, compileSdk/targetSdk 35. Paquete y applicationId: `app.getslots` (sale del dominio getslots.app; **el applicationId no se puede cambiar una vez publicado en Play**).
**Nombre:** en todo lo visible y en los identificadores se usa siempre «Slots». «HotSlot» es el nombre interno viejo del repo y no debe aparecer en la app de Android.
Previsto: Room (datos), Firebase Auth, WorkManager (revalidación de licencia), Play Billing, Glance (widget).

## Build
Desde `apps/android/`:
- `./gradlew :app:assembleDebug`
- Necesita `local.properties` con `sdk.dir=...` (no se commitea) y JDK 17.

## Decisiones
- **Portapapeles:** desde Android 10 no se lee en segundo plano. Se lee solo con la app (o una pantalla transparente) en primer plano: mosaico de ajustes rápidos y «Compartir hacia Slots». Pegar = tocar el slot y queda copiado (widget, notificación, app). **Sin servicio de accesibilidad** (Play lo rechaza). Teclado propio (IME): fase 2, a validar con Gian.
- **Datos:** local (Room), sin sync en v1. Mismo modelo que iPhone: bibliotecas, slots ilimitados por biblioteca (mínimo 5; los 5 primeros solo se vacían, los vacíos de más se pueden quitar), de texto, imagen o archivo, reordenables arrastrando en modo Editar; historial con límite 10–200.
- **Licencia:** contrato en `shared/api/license.md`. `hardwareId` = SHA-256 de `slots-hw-v1:` + `ANDROID_ID`.
- **Colores:** `shared/design/tokens.json` → `ui/theme/SlotsTheme.kt`.
- **Paridad con iPhone:** la app de iPhone (rama `ios-app`) es la referencia de diseño y comportamiento. El historial está oculto (`Features.HISTORIAL`), como en la 1.0.1.
- **Tema:** claro / oscuro / automático (`shared/design/dark-theme.md`). En pantallas no se escribe blanco ni negro a mano salvo sobre colores propios de un slot o imágenes.
- **Textos:** español como fuente, inglés por idioma del sistema (`values/` en inglés, `values-es/`).

## Cuenta (Firebase)
- App `app.getslots` en el proyecto `slots-app-65932`. `app/google-services.json` **no se commitea** (repo público). Para bajarlo:
  `firebase apps:sdkconfig ANDROID 1:795096193381:android:ecb7aaef2a5f47b701e98c --project slots-app-65932 --out app/google-services.json`
- Sin ese archivo la app compila y abre sin inicio de sesión.
- Solo en debug: `adb shell am start -n app.getslots/.MainActivity --ez sinCuenta true` saltea el inicio de sesión.
