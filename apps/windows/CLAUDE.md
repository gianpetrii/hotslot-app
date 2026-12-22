# Slots para Windows

App de Windows de Slots (gestor de portapapeles con slots fijos). Reglas generales en el `CLAUDE.md` de la raíz; acá va lo específico.

## Reglas
- Se trabaja solo en `apps/windows/`. Lo que haga falta en otra plataforma o en el backend va a `BACKLOG.md › Pendientes por plataforma`.
- `shared/` se edita siguiendo `shared/README.md`. Leer `shared/` antes de decidir colores, textos de producto, precios o contrato.
- No se comparte código con las apps Apple: se comparte el contrato (`shared/`) y el diseño (`shared/design/tokens.json`).
- Español rioplatense en textos; código y commits en español.

## Stack (aprobado 2026-12-14)
Tauri 2: núcleo en Rust (`src-tauri/`), interfaz web sin bundler por ahora (`ui/`), WebView2.
Compuerta: el hito 0 (spike) valida el stack. Si el pegado o el panel no andan bien, se reevalúa (alternativa: .NET + WPF).

## Decisiones técnicas
- **Panel**: ventana `WS_EX_NOACTIVATE` para no sacarle el foco a la app destino.
- **Pegado**: guardar la ventana activa al disparar el atajo, escribir el portapapeles, soltar los modificadores apretados y mandar Ctrl+V con `SendInput`. Si falla (ventana elevada, UIPI): dejar copiado y avisar, como en Mac.
- **Atajos por defecto**: pegar `Ctrl+Shift+A/S/D/Q/W`; guardar `Ctrl+Shift+Alt+A/S/D/Q/W`. Nunca `Ctrl+Alt+letra` (es AltGr en teclados en español). Todos reasignables.
- **Apariencia**: roles de `shared/design/tokens.json` como variables CSS en `ui/`; Automático/Claro/Oscuro con `set_theme` de Tauri (hoy en el menú de la bandeja; va a Ajustes cuando exista). Nada de `#FFFFFF`/`#000000` sueltos en pantallas.
- **Datos**: SQLite en `%LOCALAPPDATA%\Slots`, imágenes como archivos. Solo local en la v1 (sin sync).
- **Cuenta y licencia**: Firebase Auth por REST + `POST /license` (contrato en `shared/api/license.md`). `hardwareId` = SHA-256 de `slots-hw-v1:` + MachineGuid. Flag `isEnforced` apagado hasta probar el backend.
- **Pago**: checkout de Polar en el navegador.
- **Distribución**: instalador directo firmado + updater de Tauri. Microsoft Store, después.

## Entorno
Se desarrolla desde una Mac: el código de Windows no se puede compilar ni probar acá. Compilar y probar en una VM/PC con Windows 10 22H2 o 11, o con GitHub Actions `windows-latest`.

## Build (en Windows, con Rust y Node instalados)
```
cd apps/windows
npm install
npm run dev      # desarrollo
npm run build    # instalador
```
Los íconos (`src-tauri/icons/`) se generan con `npx tauri icon <png>`; todavía no existen.

## Estado
Hito 0 (spike) en curso. Ver `BACKLOG.md` en la raíz para pendientes.
