# Slots para Windows

App de Windows de Slots (gestor de portapapeles con slots fijos). Reglas generales en el `CLAUDE.md` de la raíz; acá va lo específico.

## Reglas
- Se trabaja solo en `apps/windows/`. Lo que haga falta en otra plataforma o en el backend va a `BACKLOG.md › Pendientes por plataforma`.
- `shared/` se edita siguiendo `shared/README.md`. Leer `shared/` antes de decidir colores, textos de producto, precios o contrato.
- No se comparte código con las apps Apple: se comparte el contrato (`shared/`) y el diseño (`shared/design/tokens.json`).
- Español rioplatense en textos; código y commits en español.

## Stack (aprobado 2026-12-14)
Tauri 2: núcleo en Rust (`src-tauri/`), interfaz web sin bundler (`ui/`), WebView2.
Compuerta: probar pegado y panel en Windows valida el stack. Si el pegado o el panel no andan bien, se reevalúa (alternativa: .NET + WPF).

## Mapa del código
- `src-tauri/src/datos.rs`: modelo y reglas (bibliotecas, slots, historial, ajustes). Sin nada de Windows; tiene las pruebas.
- `lib.rs`: atajos, bandeja, ventanas y comandos. `portapapeles.rs`: leer/escribir. `paste.rs`: Win32.
- `ui/`: panel (`index.html`, `app.js`, `estilos.css`), textos ES/EN (`textos.js`) y aviso flotante (`aviso.html`).

## Decisiones técnicas
- **Panel**: ventana normal; guarda la ventana anterior, se cierra al pasar a otro programa y devuelve el foco al pegar.
- **Aviso flotante**: `WS_EX_NOACTIVATE`, arriba al centro (equivale al aviso del notch).
- **Pegado**: escribir el portapapeles, soltar los modificadores apretados y Ctrl+V con `SendInput`. Si la app destino corre como administrador, queda copiado y avisa (Windows descarta la entrada sin informar error).
- **Atajos por defecto**: panel `Ctrl+Shift+Espacio`, pegar `Ctrl+Shift+A/S/D/Q/W`, guardar `Ctrl+Shift+Alt+...`. Nunca `Ctrl+Alt+letra` (AltGr). Se graban en Ajustes.
- **Apariencia**: roles de `shared/design/tokens.json` como variables en `ui/estilos.css`; Automático/Claro/Oscuro en Ajustes.
- **Datos**: `%APPDATA%\Slots` (`slots.json`, `imagenes/`, `slots.log`). JSON con escritura atómica; si se daña se aparta, no se borra. Solo local en la v1. El log nunca guarda contenido copiado.
- **Privacidad**: no se captura lo que los gestores de contraseñas marcan como excluido.
- **Cuenta y licencia (pendiente)**: Firebase Auth por REST + `POST /license` (`shared/api/license.md`). `hardwareId` = SHA-256 de `slots-hw-v1:` + MachineGuid. `isEnforced` apagado, como en Mac.
- **Pago (pendiente)**: checkout de Polar en el navegador.
- **Distribución**: instalador NSIS por usuario; firma y updater pendientes.

## Entorno
Se desarrolla desde una Mac. Acá: `cargo test`, `cargo check --target x86_64-pc-windows-msvc` (con un `llvm-rc` vacío en el PATH) y la interfaz en un navegador simulando `window.__TAURI__`.
GitHub Actions (`windows-latest`) compila, corre las pruebas, arma el instalador y hace una prueba de humo.

## Build (en Windows, con Rust y Node)
```
cd apps/windows
npm install
npm run dev
npm run build
```

## Falta
Cuenta y licencia, checkout, firma y updater. Arrastrar archivos desde el Explorador a un slot. Ver `BACKLOG.md`.
