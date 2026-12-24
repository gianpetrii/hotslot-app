# Cambios en `shared/`

Una línea por cambio, lo más nuevo arriba. Formato: `AAAA-MM-DD · qué cambió · afecta a: mac, ios, windows, android, web`.
Si afecta a otra plataforma, agregá además una tarea en el `BACKLOG.md` (sección «Pendientes por plataforma»).

- 2026-12-08 · `license`: campo opcional `appleTransaction` en el body y suscripción de App Store como fuente de acceso (compatible; no cambia la respuesta) · afecta a: mac (informativo), ios
- 2026-12-17 · iOS incorpora español/inglés con selector en Ajustes › General; reutiliza `HotSlot/Localization/EnglishStrings.swift` del Mac (solo lectura) y suma su propia tabla; sin cambios de contrato · afecta a: ios (informativo para mac)
- 2026-12-17 · iOS incorpora el tema oscuro (selector Automático/Claro/Oscuro en Ajustes › General); `SlotsCore/Design/SlotsTheme.swift` ahora arma el color dinámico también con UIKit y `Appearance.swift` queda solo para macOS (`#if os(macOS)`); sin cambios de valores · afecta a: ios (informativo para mac)
- 2026-12-23 · `license`: la respuesta ahora lleva `uid`, `nonce` y `sig` (firma Ed25519) y el body acepta `nonce`; las apps deben verificar la firma antes de dar acceso (ver «Respuesta firmada» en `shared/api/license.md`). Además `allowlist/{email}` acepta `until` opcional y `free` devuelve ese `until`. Cambios **compatibles**: las apps sin verificar siguen funcionando · afecta a: mac (1.7.0), ios, windows, android (verificar la firma)
- 2026-12-16 · Tema oscuro: `piedra` (tarjeta de slot por defecto) pasa a `#4A453F` en oscuro porque con `#2C2A27` se confundía con Tinta; el resto de superficies no cambia · afecta a: mac, ios, windows, android (informativo)
- 2026-12-15 · Tema oscuro: `superficie` pasa a `#2C2A27` (las tarjetas se confundían con el fondo), `teclaFondo` a `#3A3734` y el `acento` de texto a `#F26A3A` (contraste 4,7:1); valores `oscuro` aún sin apps publicadas que los usen · afecta a: mac, ios, windows, android (informativo)
- 2026-12-15 · Paleta oscura alineada con la de la landing (`docs/index.html`): `fondoBase #0F0E0D`, `superficie #262422`, `acento #EE5A26`, `textoSecundario #A9A39C`, etc.; solo valores `oscuro` nuevos (aún sin apps que los usen) · afecta a: mac, ios, windows, android (informativo)
- 2026-12-15 · Tema oscuro: se agrega `shared/design/dark-theme.md` y, en `tokens.json`, la clave `oscuro` por color y la sección `roles` (claro/oscuro); cambio **compatible**, no se tocó ningún valor claro · afecta a: mac (1.7.0), ios, windows, android (usar los roles desde el diseño)
- 2026-12-04 · `license` acepta `hardwareId` y la prueba se cuenta desde el dispositivo más viejo; compatible con clientes sin el campo · afecta a: ios, windows, android (enviar su propia huella)
- 2026-11-30 · Se crea `shared/` con tokens de diseño, contrato de licencia y decisiones de producto · afecta a: todas (informativo)
