# HotSlot — Backlog

Prioridad: **P0** urgente · **P1** importante · **P2** mejora · **P3** futuro

Estado: `[ ]` pendiente · `[~]` en progreso · `[x]` hecho

## Decisiones de producto (alineación Oct 2025 — actualizado)

- **Versión 1.0.0 publicada (nov 2026):** primera versión completa. Sync con iPhone y la app iOS quedan para la siguiente.
- **Monetización:** **30 días** de prueba → **USD 10** pago único (Lemon, `Entitlements.swift`). **UI de licencia visible**; no retomar cambios de gating/compra hasta cerrar el rediseño (ver `docs/notas/DECISIONES-REDISENO.md`).
- **Mensaje público:** **slots fijos** como lead; historial + búsqueda como complemento.
- **Distribución:** DMG notarizado + GitHub Releases.
- **Rediseño (nov 2026):** handoff Dante **fuera del repo** — enlace en `docs/notas/HANDOFF-README.md`; **solo macOS primero**, iOS después.
- **Fuera del build de usabilidad:** Sync, compras visibles, modo oscuro, iPad.

---

## Pendientes por plataforma

Cambios en `shared/` (o en otra plataforma) que le toca aplicar a cada una. Formato: `[ ] plataforma · qué · origen (fecha)`.

- [x] mac · Tema oscuro (claro/oscuro/automático): fases 0 a 4 de `shared/design/dark-theme.md` §4, publicado en la 1.6.0 (2026-12-17) · Mac (2026-12-15)
- [ ] ios · Tema oscuro con los roles de `shared/design/tokens.json`, selector Apariencia en Ajustes y cambio en caliente (ver `shared/design/dark-theme.md` §5) · Mac (2026-12-15)
- [ ] windows · Tema oscuro desde el diseño: diccionarios Light/Dark con los roles, seguir el tema del sistema, selector Apariencia (ver `shared/design/dark-theme.md` §5) · Mac (2026-12-15)
- [x] android · Tema oscuro con los roles, seguir el sistema y selector Apariencia en Ajustes (2026-12-22)
- [x] android · Ocultar el historial como la 1.0.1 de iPhone (`Features.history`) · paridad con iPhone (2026-12-22)
- [x] android · Cabecera: engranaje de Ajustes siempre visible · paridad con iPhone (2026-12-22)
- [x] android · Menú al mantener presionado un slot: vista previa, editar, ver contenido, renombrar, color de fondo, pegar portapapeles, mover a otra biblioteca, vaciar/eliminar · paridad con iPhone (2026-12-22)
- [x] android · «Nuevo slot» de la grilla crea un slot vacío y pide el nombre · paridad con iPhone (2026-12-22)
- [x] android · Modo Editar: asa en las tarjetas, arrastrar intercambia, soltar sobre «Nuevo slot» manda al final y sobre una biblioteca lo mueve · paridad con iPhone (2026-12-22)
- [x] android · Ordenar bibliotecas (menú «Mover a la izquierda/derecha») y avisar nombre repetido · paridad con iPhone (2026-12-22)
- [ ] android · Reordenar las pastillas de bibliotecas arrastrando · paridad con iPhone (2026-12-22)
- [ ] android · «Continuar con Apple»: quien creó su cuenta con Apple en iPhone todavía no puede entrar en Android (hace falta un Service ID de Apple configurado en Firebase) (2026-12-22)
- [ ] android · Antes de publicar: registrar en Firebase el SHA-1 de la firma de release y de Play App Signing, o Google Sign-In falla en la versión de la tienda (2026-12-22)
- [ ] android · Probar con una cuenta real: email y verificación, pantallas de bloqueo (prueba vencida, 3 dispositivos, email sin confirmar) y eliminar cuenta. Google y la licencia firmada ya andan (2026-12-27)
- [x] android · Verificar la firma Ed25519 de la respuesta de `license` y usar la hora firmada del servidor · Mac (2026-12-23) · Android (2026-12-27)
- [x] android · Slots sin nombre con vista previa del texto y «Nuevo slot» como en iPhone · iOS (2026-12-24) · Android (2026-12-27)
- [ ] android · Antes de publicar: cobrar la suscripción con Google Play Billing (el servidor tiene que reconocer la compra, como con Apple) y recién ahí encender `LICENCIA_ACTIVA` (2026-12-27)
- [x] android · Editor de slot a pantalla completa (Cancelar/Guardar, descartar cambios, pegar, cambiar a imagen, mover) · paridad con iPhone (2026-12-22)
- [x] android · «Nuevo slot»: tarjeta del portapapeles, nombre sugerido y sacar foto · paridad con iPhone (2026-12-22)
- [x] android · Ajustes con pestañas (General, Cuenta, Widgets), confirmar antes de borrar biblioteca, ayuda y versión · paridad con iPhone (2026-12-22)
- [x] android · Selector de idioma español/inglés en Ajustes · paridad con iPhone (2026-12-22)
- [x] android · Bienvenida de 2 páginas con botón Atrás y demo animada; aviso de deshacer, atenuado y vibración al copiar · paridad con iPhone (2026-12-22)
- [ ] android · Widget con páginas y biblioteca configurable; pantalla de carga animada · paridad con iPhone (2026-12-22)
- [ ] ios · Enviar `hardwareId` al chequear la licencia (ver `shared/api/license.md`) · Mac (2026-12-04)
- [ ] ios · Aplicar el sistema de licencia (login obligatorio, 3 dispositivos, contrato en `shared/api/license.md`) · Mac (2026-11-30)
- [ ] ios · Revisar reglas de Apple para cobrar la suscripción en iPhone antes de prometer «una suscripción para todo» · Mac (2026-11-30)
- [ ] backend · Aceptar compras de Google Play en `license`: campo `googlePurchaseToken`, validar con la API de Google Play (suscripciones), vincular a la cuenta con `obfuscatedExternalAccountId` derivado del uid y recibir renovaciones/cancelaciones por notificaciones en tiempo real (Pub/Sub). Documentar en `shared/api/license.md` · Android (2026-12-14)
- [ ] backend · Traer `appleTransaction` a `shared/api/license.md` en `main` (hoy solo está en `ios-app`) · Android (2026-12-14)

---

## Crítico / Funcionalidad

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P0 | **Accesibilidad (TCC):** aviso del sistema funcionando en DMG (v0.21.0): sin App Sandbox y aviso traído al frente sobre las ventanas flotantes de Slots. Validado por Gianluca. |
| [x] | P0 | Fix pegado al clic en historial (Button + paste tras cerrar panel) |
| [x] | P0 | Fix ventana de Ajustes (hotkeys, slots, general) |
| [x] | P0 | Quitar highlight automático del ítem más reciente |
| [x] | P0 | Pegado: firma Apple Development + CGEvent (TCC ad-hoc invalidaba Accesibilidad) |
| [x] | P0 | Grabador de atajos: app agent + `.regular` al abrir Ajustes (el recorder sí graba) |
| [x] | P0 | Atajos grabados no aplican hasta relanzar (re-registrar al cerrar Ajustes) |
| [x] | P1 | Defaults de slots: pegar ⌘⇧A S D Q W y guardar ⌘⌃A S D Q W |
| [x] | P1 | Confiabilidad del paste — reintentos y mejor feedback |

## UI / Panel

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P0 | Quitar botón de copiar a la derecha en filas del historial |
| [x] | P0 | Agregar pin para fijar ítems arriba del historial |
| [x] | P0 | Restaurar título "Historial" + separador entre Slots e Historial |
| [x] | P0 | Animar cambios del listado al escribir en el buscador |
| [x] | P1 | Reordenar historial con drag & drop |
| [x] | P1 | Filas más útiles: imagen grande, texto sin ícono, fecha de copiado, pin cuadrado |
| [x] | P1 | Layout dos columnas: buscador arriba, slots a la izquierda, historial a la derecha |
| [x] | P0 | Drag de slot arrastra el panel (`isMovableByWindowBackground`); el drop no llega |
| [x] | P0 | Overlay en slot: atajo de pegar + cruz encima del contenido (también si está vacío) |
| [x] | P2 | Cruz de vaciar al mismo tamaño visual que el badge de atajo (no más grande) |
| [x] | P1 | Arrastrar un ítem del historial a un slot para guardarlo ahí |
| [x] | P1 | **Clic en slot/historial:** copiar al portapapeles (default) o pegar donde estaba el cursor (Ajustes). Atajos siguen pegando. Validado. |
| [~] | P1 | **Archivos en slots e historial:** primera etapa en 0.24.0 (referencia con bookmark, un archivo por slot, captura desde Finder, soltar sobre un slot del panel). Soltar archivos sobre la barra del notch ya funciona (validado). Falta validar con el DMG y la segunda etapa: archivos de Mail, Fotos o descargas del navegador (promesas de archivo) |
| [x] | P1 | Ver mejor el contenido de un slot (peek al hover; no copiar el expand de filas) |
| [x] | P1 | Sonidos por acción (éxito vs no se pudo pegar vs guardado vs vacío) |
| [x] | P1 | Reordenar ítems **pinneados** con drag & drop (orden persistente entre pines) |
| [x] | P2 | Metadata en español ("Imagen PNG" en vez de "PNG image") |
| [ ] | P2 | Sección visual separada para ítems pinneados vs recientes — descartado: ya se entiende |

## Ajustes

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P1 | Animar apertura/cierre de Ajustes (mismo lenguaje que el panel) |
| [x] | P1 | Panel principal oculto mientras Ajustes está abierto; al cerrar se reabre el popup |

## Animaciones

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P1 | Animaciones de apertura/cierre más notorias (spring + slide) |
| [x] | P0 | Unfold de apertura (clip fijo; no redimensionar la ventana) |
| [ ] | P2 | Animación stagger al abrir (filas entran una a una) |
| [ ] | P2 | Limpiar `RichText/` (formato de textos) cuando el texto ya no está en historial ni en slots |
| [x] | P2 | Expand/collapse de filas: texto animado; imagen crece desde arriba sin el “bajón” |
| [x] | P2 | Onboarding de primera vez (tour saltables, repetible) |
| [ ] | P3 | Grabar referencia del Clipboard nativo y afinar timing |

## Rediseño Slots (handoff Dante · ver `docs/notas/HANDOFF-README.md`)

Objetivo: **build de prueba de usabilidad en Mac**. Alcance y acuerdos: `docs/notas/DECISIONES-REDISENO.md`. Lo que **Dante** debe validar explícitamente: `docs/notas/REVISION-PANEL-PARA-DANTE.md` (solo ítems que cargue Gianluca).

| Estado | Etapa | Alcance (macOS primero) |
|--------|-------|-------------------------|
| [x] | **0** | Diagnóstico — OK nov 2026 |
| [x] | **1** | Tokens, fuentes, ícono, modelo Library/Slot/HistoryItem, fixture, eventos |
| [ ] | **2** | ~~iOS 00–13~~ **pausado** hasta validar Mac |
| [x] | **3** | Núcleo Mac: notch, historial oculto (concealed), sync workspace, atajos |
| [x] | **4** | Panel Mac handoff (header, bibliotecas, guardar portapapeles, onboarding 3, ajustes sidebar, arranque) |
| [~] | **5** | Humo Mac, versión, DMG, guía de prueba final |

## Landing web (handoff Dante · `dante/entregas/2026-11-02-landing-v1/`)

Objetivo: **preventa + demo en vivo** alineada a marca Slots; la app sigue en GitHub Releases (`/releases/latest`).

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P1 | Publicar landing Dante como `docs/index.html` + favicon |
| [x] | P1 | Enlaces **Beta Mac** y **Privacidad** (`privacy.html`) en nav y pie |
| [x] | P1 | **Cambio de idioma:** al pasar de español a inglés (y al revés) la página se funde, el texto cambia oculto y vuelve. El scroll se queda en el mismo tramo. Sin animación si el sistema la reduce |
| [x] | P1 | **Barra del notch:** al pasar el mouse por el notch (o el centro de la barra de menú) baja una barra con los 5 slots en cuadrados iguales, con el mismo estilo del panel, y las bibliotecas debajo para cambiar de vista. Clic en slot con contenido copia o pega según Ajustes; en slot vacío guarda el portapapeles. Chip de atajo de solo lectura. Un botón redondo abre el panel completo. Se cierra sola tras cualquier clic y no se abre con el panel, Ajustes o el onboarding visibles. Sin historial, sin edición ni arrastre: eso queda en el panel. Validado por Gianluca |
| [ ] | P1 | **Formspree / waitlist:** pegar `WAITLIST_ENDPOINT` (ver `dante/entregas/2026-11-02-landing-v1/LEEME.md`) |
| [ ] | P2 | **og:image** 1200×630 para compartir en redes |
| [ ] | P2 | Validar promesas de lista (beta, preventa, mes gratis) con producto — LEEME §5 |
| [ ] | P2 | Deploy Vercel tras push; smoke ES/EN, móvil, formulario |
| [ ] | P3 | Video hero `VIDEO_SRC` cuando exista mp4 liviano |
| [ ] | P3 | Analytics (Plausible / Vercel) si pautan |

### Panel rediseño Mac (handoff)

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P2 | **Bibliotecas:** reorden drag + eliminar + renombrar (confirmación eliminar); dwell slot→pill |
| [~] | P2 | **Panel UX** — oleada nov 2026 (tabla «Panel UX — validación Gianluca» más abajo) |
| [ ] | P2 | **Grilla slots:** tamaños editables por slot (cuadrado vs alto) |

| Estado | Pri | Tarea post-usabilidad |
|--------|-----|------------------------|
| [ ] | P1 | **Reactivar monetización** (trial de 30 días, Lemon, compra, gating slots 2–5). Nota: el trial pasó de 90 a 30 días en el código; instalaciones con más de 30 días quedan limitadas al slot 1 salvo licencia |

## iOS y sync (decisión nov 2026)

- **Sync entre Mac e iPhone:** iCloud con **CloudKit, base privada** del usuario. Sin servidor propio ni base alojada por nosotros; los datos viajan por la cuenta de iCloud de cada persona.
- **Antes del target iOS:** decidir el modelo de datos. Hoy todo vive en JSON (`slots.json`, `libraries-workspace.json`, `history.json`); hay que migrarlo a SwiftData o Core Data, o escribir una capa de sync propia sobre CloudKit. Hacerlo una sola vez.
- **Archivos en slots:** la referencia (ruta + bookmark) no sirve entre dispositivos. Recomendación: primera versión del sync sin contenido de archivos (en el iPhone se ven con nombre y tamaño como «Solo en tu Mac»); subir el contenido como `CKAsset` con tope de tamaño queda para una versión posterior. Decidido por Gianluca.
- **Analytics y versión web:** si hay versión online con cuentas, se puede pasar la telemetría a opt-out solo para instalaciones nuevas, o volver a preguntar a quienes ya respondieron. No cambiar el modo de quien ya decidió sin avisar, y actualizar la política de privacidad.
- **Versión web (para computadoras de trabajo donde no se puede instalar):** caso de uso real, a retomar después de iOS. Alcance pensado: ver los slots de cada biblioteca, copiar uno, y guardar en un slot lo que se copió. Un historial en la web es posible técnicamente, pero queda fuera del primer alcance. Hay dos caminos y falta elegir:
  - **A) CloudKit JS + «Iniciar sesión con Apple»:** sin servidor ni mails propios, pero exige cuenta de iCloud y la web solo ve lo que el sync ya subió.
  - **B) Backend propio con login por mail, Apple o Google:** funciona sin iCloud, pero implica alojar cuentas y datos, y actualizar la política de privacidad («sin recolección de datos» deja de ser cierto).

## Otros

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P2 | Detectar / avisar conflictos de atajos (no auto-cambiar el default) |
| [ ] | P2 | Modo depuración clipboard más pulido |
| [ ] | P3 | Localización ES/EN completa |
| [x] | P1 | Ícono de app: `docs/portapapeles.png` (Magnific / Flaticon) → AppIcon + menu bar |
| [x] | P1 | Distribución directa v0.16 (Developer ID, notarización, landing, GitHub Release) |

---

## Correcciones de Dante V1 macOS (nov 2026)

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P1 | Renombrar slot solo con clic derecho; apertura/cierre y cambio de biblioteca más rápidos; esquinas del degradé; sin sombra rectangular; alineación del historial |
| [x] | P1 | Copiar: sonido y aviso al instante; avisos unificados en la barra del notch; notch se cierra más rápido |
| [x] | P1 | Soltar slot o ítem del historial sobre otra biblioteca → primer slot vacío (o aviso); corregido el intercambio errado al esperar sobre la pastilla |
| [x] | P2 | Colores de slot (#111111, #E2501D, #E7DED2, Piedra #E6E3DE predeterminado) con círculo; primera línea de la card con las palabras |
| [x] | P2 | Ajustes con el marco nuevo, transición entre pestañas y Atajos simplificado |
| [x] | P1 | Arrastrar un ítem del historial no siempre arrancaba al primer clic: el arrastre solo valía sobre el texto; ahora cubre toda la fila. Validado por Gianluca |
| [~] | P1 | **Más slots por biblioteca** (documento de Dante): hecho en la rama `mas-slots` (modelo, grilla con scroll, «Nuevo slot», ⌘N, ⌘V, soltar del historial, reordenar moviendo). Falta validar y afinar con los HTML y el video de Dante (flip al guardar, animación de reordenar con cards que se deslizan, slot de imagen de 2 filas). Decidido: slots ilimitados para todos, con licencia al mes; el notch muestra solo los primeros 5 |
| [ ] | P2 | Papelera para recuperar slots borrados (recomendado: sincronizada por iCloud, vaciado a los 30 días) |
| [ ] | P2 | Dark mode con Liquid Glass más oscuro |
| [ ] | P2 | Landing: página de descarga según la imagen de Dante |

## Tanda 1.3.0 — correcciones de Dante del 18/11 + pendientes de Gianluca

Material de Dante en `dante/entregas/` (no se commitea): Ajustes v2, Tutorial v5, Cuenta v1 y la nota «SLOTS correcciones 18-11».

### Hecho (sin commitear, falta que Gianluca lo valide en Xcode)

| Estado | Pri | Tarea |
|--------|-----|-------|
| [~] | P1 | **Ajustes v2:** vidrio con valores fijos (sin material que cambie con el fondo), Inter Tight, menú lateral, cards y filas del paquete de Dante (`SettingsKit.swift`), ventana 820×660 |
| [~] | P1 | **Ajustes se cierra al clickear afuera o en otra app** (no mientras hay un diálogo, el aviso de Accesibilidad o una página externa) |
| [~] | P1 | **Panel:** dos barras de scroll (queda la fina, centrada en el hueco), sombra del hover de las pills cortada abajo, cambio de biblioteca más fluido (sin reconstruir la vista), apertura más rápida |
| [~] | P2 | **Vaciar historial** ahora pide confirmación (regla de Dante para acciones que borran) |

### Pendiente

| Estado | Pri | Tarea |
|--------|-----|-------|
| [x] | P1 | **Landing: descarga directa del último DMG.** Cada release sube además `Slots.dmg` (nombre fijo) y la landing apunta a `releases/latest/download/Slots.dmg`. Hecho con la 1.3.0 |
| [~] | P1 | **Feedback de copiado igual al de iOS:** hecho en el panel (título «Copiado», tilde, resplandor naranja, otras cards apagadas, aparece en 80 ms; el cierre del panel no cambió). Falta llevarlo a las cards de la barra del notch y que Gianluca lo valide |
| [~] | P1 | **Tutorial de primera vez (v5 de Dante):** hecho en `HotSlot/UI/Tutorial/` — bienvenida, pop-up y recorrido de 8 pasos sobre un panel de muestra en memoria (no toca los datos del usuario); flag `tutorialVisto`; aparece tras el onboarding y se repite desde Ajustes › General › Ayuda. Falta validarlo en pantalla (blur, tiempos, teclado). Paquete: `dante/entregas/2026-11-18-tutorial-v5` |
| [ ] | P1 | **Animación de llegada de un slot en el notch** (pop + halo naranja): funciona en el panel, no se ve en el notch. Hay un cambio sin commitear en `NotchShelfView.swift` que no lo arregló |
| [ ] | P1 | **Slots de tamaño variable / filas editables** (slot 1 cuadrado para que entren 6, opción horizontal). Disruptivo: confirmar el diseño antes de empezar |
| [ ] | P2 | **Grabador de atajos propio** con el estilo de Dante (campo de 40, borde naranja al grabar). Hoy se usa el grabador nativo de la librería. Tarea aparte, cuando Gianluca lo pida |
| [x] | P2 | **Ventana de Ajustes sin marco** (radio 32, sin botones de cerrar/minimizar/zoom; se cierra con Esc, ⌘W o clic afuera; se mueve arrastrando el fondo). Decidido con Dante. Falta que Gianluca la revise |
| [ ] | P2 | **Control de número en Ajustes** (límite del historial, 10 a 500): la hoja de componentes de Dante no tiene uno; Gianluca le pide que lo sume |
| [~] | P1 | **Cuenta (v1 de Dante) con Firebase Auth.** Decidido (21/11): Firebase Auth, proveedores Apple, Google y email con contraseña (no hay código de 6 números ni link por mail: el link exige Universal Links en una app Developer ID). Primera versión: iniciar y cerrar sesión, eliminar cuenta, pestaña Ajustes › Cuenta y política de privacidad actualizada. Guarda solo email, proveedor e identificador; no toca slots ni licencia (vincular la licencia queda para después y necesita servidor). Pasos: 1) Gianluca crea el proyecto Firebase y la app Apple (com.hotslot.app) y activa los proveedores; 2) prueba técnica: SDK + sesión en un build firmado Developer ID (riesgo: Keychain sin sandbox); 3) pantallas con el estilo de la app (opciones, email y contraseña, listo); 4) borrar cuenta; 5) privacidad. Coordinado con la sesión de iOS (licencia StoreKit independiente) |
| [ ] | P3 | Pendientes provisionales de Dante: flip de 400 ms al guardar con ⌘V (proponemos fundido de 200 ms + «Guardado»), imágenes de 2 filas en slots 6+, alto de fila 218 / panel fijo |

## Lanzamiento: cuenta, licencia e idioma (decidido 29/11/2026)

Decisiones de Gianluca: login obligatorio en Mac y iPhone; licencia **anual de USD 9,99 por cuenta** (no más claves); **prueba gratis de 30 días que empieza al crear la cuenta** y vale para todos los dispositivos de esa cuenta; al vencer, **se bloquea todo**; límite de **3 dispositivos por cuenta** (revisar si hay reclamos); nadie pagó todavía (no hay licencias que respetar); acceso gratis para Gianluca, su socio y los beta testers.

| Estado | Pri | Tarea |
|--------|-----|-------|
| [ ] | P0 | **Idioma (inglés y español):** hoy la app está solo en español. Detectar el idioma al primer arranque (propuesta: idioma del sistema, no la IP: más fiable y sin enviar datos a un tercero), por defecto inglés si no es español, y que se pueda cambiar en Ajustes. Implica pasar todos los textos a un catálogo de cadenas y traducirlos (incluye tutorial, cuenta, licencia y avisos), más la política de privacidad y los términos en inglés. Hacerlo primero: todo lo nuevo se escribe ya localizado |
| [ ] | P0 | **Licencia por cuenta:** servidor mínimo (Firebase Cloud Functions + Firestore, plan Blaze con alerta de gasto) que recibe el aviso de pago de Polar (suscripción anual) y guarda hasta cuándo está vigente cada cuenta; la prueba de 30 días se cuenta desde la creación de la cuenta con hora del servidor; la app valida cada 7 días con 14 de tolerancia sin internet; pantalla de bloqueo con «Suscribirme» al vencer; lista de dispositivos en Ajustes › Cuenta (máximo 3, se puede quitar uno); acceso libre por lista de mails verificados (Gianluca, socio, beta testers) |
| [ ] | P0 | **Login obligatorio:** después del tutorial la cuenta deja de ser opcional («Ahora no» desaparece); quien ya usa la app crea su cuenta al actualizar y empieza ahí su prueba |
| [ ] | P1 | **Inicio de sesión con Apple por navegador** (el DMG no puede llevar el permiso nativo): Servicio ID y clave en Apple Developer, configurado en Firebase; prototipo primero (plan B: Mac App Store) |
| [ ] | P1 | **Perfil:** nombre y apellido guardados en Firebase Auth (gratis) y foto solo local; sumar a la política de privacidad |
| [ ] | P1 | **Actualizaciones:** la ventana de «hay una versión nueva» siempre por delante del panel; puntito en el ícono de la barra de menú mientras haya una pendiente; revisión automática diaria (ya activa por defecto) |
| [ ] | P1 | **Tutorial:** en el paso del notch, mostrar la barra desplegándose (con el panel de ejemplo oculto) |
| [ ] | P1 | **Términos del servicio y política de reembolso** (hace falta por el cobro): borrador y revisión |

## Panel UX — validación Gianluca (nov 2026)

Probar en Mac (ideal: app en **Aplicaciones**). Marcar acá; **no** duplicar en otros `.md` salvo `REVISION-PANEL-PARA-DANTE.md` cuando toque Dante.

| Estado | ID | Tema |
|--------|-----|------|
| [x] | V2 | Animación al **cambiar biblioteca** |
| [x] | V3 | **Reorden:** fantasma en el lugar de origen, las pills se separan, al soltar queda ahí · **Tacho:** se agranda (oscuro + naranja), soltar → confirmación con «No volver a preguntar» (reactivable en Ajustes → General) |
| [x] | V4–V5 | **Historial:** saltos de línea visibles · 2 renglones cerrado, hasta 8 al expandir, solo expande si el texto quedó cortado · pin arriba a la derecha sin fondo (fondo blanco solo sobre imagen agrandada), fijado = contorno naranja |
| [ ] | V4b | **Pegar con estilos:** primera pasada en 0.22.1 conservó algunas marcas y no todas. Alcanza por ahora. Volver a probar con el DMG 0.23.0 (negrita, saltos de línea, texto plano si el destino no acepta formato) |
| [x] | V6–V7 | **Chips:** cruz y atajo con la misma pastilla (arena en card clara, blanca sobre imagen o fondo oscuro). Al aparecer la cruz, «Slot N» se corre a la derecha |
| [x] | V8 | Texto blanco + velo arriba/abajo en degradé, imagen y fondo oscuro |
| [x] | V9–V10 | Lápiz junto al nombre de biblioteca / a la derecha en slots · transición al editar · Enter o clic fuera guarda (el clic no dispara la otra acción) · Escape cancela · slots vacíos se renombran y el nombre se conserva al vaciar |
| [x] | V11 | *(confirmado en pasada anterior)* |
| [x] | V12 | Oleada de panel cerrada. Queda afuera V4b (pegar con estilos), que se prueba con un DMG |
| [x] | V13 | **Hover:** la misma sombra cálida en slots con contenido, filas del historial, pills no seleccionadas y «+». Sin sombra en slots vacíos. Naranja sólido solo al soltar encima |
| [x] | V14 | **Clic:** el slot se llena de su propio color, sin texto, un instante antes de cerrar. En el historial solo cambia el fondo a papel y el texto sigue. Al reabrir queda limpio. La velocidad del cierre no cambia |
| [x] | V16 | **Fondos de slot:** predeterminado = papel. Vaciar muestra el estilo vacío pero recuerda el color y lo restaura al guardar. El paso entre vacío, color y contenido se funde. El color persiste al reabrir y al cambiar de biblioteca |
| [x] | V17 | **«+» de bibliotecas:** hover = solo sombra. Clic = pulso de escala que se ve aunque sea instantáneo, y después abre el formulario. Pills no seleccionadas validadas |
| [x] | V15 | **Aviso del notch:** píldora negra al copiar, guardar o pegar. Naranja solo si pide una acción (accesibilidad, slot vacío). La barra desplegable con los 5 slots queda en P1 |
| [x] | V18 | **Hover unificado:** sombra más marcada y agrandado del 2 % en slots, pills y botones redondos (panel y notch). Las filas del historial solo cambian la sombra. Re-validación de V13. Validado por Gianluca |
| [x] | P2 | **Hover del historial:** la sombra se cortaba en los costados (el scroll la recortaba) y se veía una sombra en las letras (fondo translúcido). Ahora la lista tiene margen para la sombra y la fila pasa a papel opaco al pasar el mouse, como las cards. Validado por Gianluca |

**Dante (solo si Gianluca lo pide):** reorden de bibliotecas → `docs/notas/REVISION-PANEL-PARA-DANTE.md`.

---

## QA Mac — humo antes de tag / DMG

| Qué | Xcode Run | App en `/Applications` |
|-----|-----------|-------------------------|
| Panel, bibliotecas, guardar, Ajustes | ✅ | ✅ |
| Splash naranja al abrir | ❌ | ✅ |
| TCC Accesibilidad / pegar en otra app | ⚠️ | ✅ recomendado |

**Rápido (~15 min):** ⌥ menú → **Cargar ejemplo** · onboarding (**Empezar de cero**) · ⌘⇧V panel · cambiar biblioteca · **Guardar portapapeles** (no requiere TCC) · drag historial → slot · smoke menú contextual slot · Ajustes tabs · menú bar **Ver todo**.

**P0 TCC:** sigue en tabla Crítico arriba. **Eventos moderador:** ⌥ menú → Exportar eventos.

---

## Oleada actual (feedback testers + producto)

| Estado | Pri | Tarea |
|--------|-----|-------|
| [~] | P1 | **Sparkle** — integrado y con `SUPublicEDKey`; falta correr `generate_appcast` y subir `docs/appcast.xml` en cada release. El feed ya tiene la 0.24.0 (validado: la 0.23.0 se actualiza). Recordatorio propio agregado (aviso en el notch y línea «Actualización disponible» en el menú del ícono): falta validarlo con el próximo release |
| [x] | P1 | **Ícono menu bar más visible** — `clipboard.fill` semibold 15 pt |
| [x] | P1 | **Editar atajos desde el panel** — clic en badge → popover pegar/guardar |
| [x] | P1 | **Un solo flujo de Ajustes** — escena SwiftUI vacía + ⌘,; ventana sobre el panel; panel solo se reabre si estaba abierto |
| [x] | P1 | **Badges de atajos en vivo** — `applyStoredShortcuts` + `shortcutEpoch` al cambiar atajo |
| [ ] | P2 | **Sonido al guardar** — documentar toggle “Sonidos de acciones”; opcional sonido distinto guardar vs pegar si confunden |
| [ ] | P3 | Atajo clicable extra en barra (además del icono) — evaluar si aporta o satura la menu bar |
| [ ] | P3 | “Slots libres” en UI tipo Dynamic Island — **no aplica en Mac**; en iPhone sería otro producto |
| [~] | P1 | **Analytics (importante):** hecho en código, falta activarlo. (1) Landing: Vercel Web Analytics en `index`, `privacy` y `purchase` (hay que activarlo en el proyecto de Vercel y, si cambia `dante/entregas/2026-11-02-landing-v1/`, repetir el script en la fuente). (2) Descargas: `scripts/download-stats.sh`. (3) In-app: TelemetryDeck, **opt-in** (apagado por defecto, aviso único tras el onboarding y sección «Privacidad» en Ajustes). Inactiva hasta pegar el App ID en `Telemetry.appID`. Política de privacidad actualizada. Eventos: `App.launched`, `Slot.saved`, `Slot.firstSaved`, `Slot.used` (panel, atajo o notch), `Notch.opened`, `Library.created`, `License.purchaseClicked`, `License.activated`. Nunca contenido ni nombres |
| [x] | P1 | **Limpieza de Ajustes:** se quitó la pestaña «Slots», la sección «Depuración», el diagnóstico de Accesibilidad y el botón de probar el aviso. Nueva sección «Barra del notch» con interruptor. Validado por Gianluca |
| [x] | P1 | **Slots en una sola fuente (preparación de iOS):** `SlotStore` lee y escribe en el workspace; se eliminó el copiado con `slots.json`, que se migra una vez con copia de seguridad en `Backups/`. Validado por Gianluca |

### Propuesta rápida (cómo resolver)

- **Sparkle:** integrar framework; `appcast.xml` en GitHub Releases o CDN; firmar updates con clave EdDSA; `SUFeedURL` en Info.plist; post-release: generar appcast en script junto al `.dmg`.
- **Ícono barra:** rediseñar `MenuBarIcon` (PDF/PNG template, trazo más bold); en código probar `NSStatusItem.variableLength` + padding; fallback SF Symbol `clipboard.fill` si el asset sigue tenue.
- **Atajos en panel:** badge del overlay ya muestra el atajo → hacerlo botón; `Popover` + recorder por `pasteSlotN` / `copyToSlotN`; validar conflictos con `ShortcutConflict` inline.
- **Ajustes / testers:** `HotSlotApp` sin escena `Settings` duplicada o redirigir a `SettingsWindowController`; `presentUtilityWindow` siempre; subir `window.level` de Ajustes > panel.

---

## Siguiente oleada (histórico — orden de implementación)

1. **P0 — Drag de slots vs mover el panel.** ~~Hecho.~~
2. **P0 — Overlay de slot.** ~~Hecho.~~
3. **P0 — Atajos en caliente.** ~~Hecho: al cerrar Ajustes se `removeAllHandlers` + `registerAll` + `enable`.~~
4. **P1 — Historial → slot.** ~~Hecho: drop de un clip sobre un slot lo guarda (reemplaza). El swap entre slots se mantiene.~~
5. **P1 — Peek de slot.** ~~Hecho: popover al dwell; historial in-place; texto del peek se achica al contenido.~~
6. **P1 — Sonidos.** ~~Hecho en v0.10.0: Boop al pegar; Bubble si no hay destino/slot vacío; Funky al guardar. El atajo de guardar toma la selección, no el último clip.~~
7. **P1 — Defaults A S D Q W.** ~~Hecho: pegar ⌘⇧A/S/D/Q/W y guardar ⌘⌃ iguales. Migración v4/v5 solo si el atajo era el de fábrica; si el usuario grabó otro, no se toca.~~
8. **P1 — Ajustes.** ~~Fade al abrir/cerrar; al cerrar se reabre el popup. Sin `close()` ni resize (ViewBridge/lldb).~~
9. **P1 — Ícono.** ~~Hecho: AppIcon con padding y fondo papel; menu bar template 18 pt. Atribución en Ajustes → General.~~
10. **P1 — Orden de pines.** ~~Hecho: el drag entre pines se guarda; copiar no manda el pin arriba.~~

**Más tarde:** Archive + TestFlight.

---

## Notas de diseño

### Layout dos columnas (hecho)

Panel 572×520: buscador a todo el ancho, slots en columna izquierda (~176 px), historial a la derecha.

### Reordenar pines y slots

- **Pinnes:** el drag reordena entre pines y se guarda. Copiar un pin no lo manda arriba. Un pin nuevo se agrega al final del bloque.
- **Slots:** `swapContents` intercambia contenido. El atajo sigue atado al número. El panel ya no se mueve al arrastrar un slot.
- **Historial → slot:** hold en la fila (no el pin) arrastra; drop usa `com.hotslot.panel-drag` y el id del clip. El + verde es copiar al slot.

### Overlay: cruz vs atajo

La cruz no debe ser más grande que el badge. ~~Hecho: overlay 22×22, mismo alto que el badge compacto.~~

### Peek de contenido en slots

La columna es fija (~176 px, cinco tarjetas). Expandir como en el historial (más alto, más líneas) empuja al resto o recorta. No copiar ese patrón.

Dirección: **peek**, no grow. ~~Hecho: popover al dwell, a la derecha. Historial sigue expandiendo in-place. Texto del peek se achica al contenido, con tope y scroll. Imagen tamaño fijo.~~

### Conflictos de atajos

No auto-robar ni cambiar el default si otra app ya lo usa. Avisar y dejar que el usuario grabe otro. Default de producto: ⌘⇧A/S/D/Q/W (pegar) y ⌘⌃ iguales (guardar). Quien tenía 1–5 o ⌘⌥ de fábrica pasa a esos; atajos personalizados se conservan.

### Ícono (hecho)

Fuente: [portapapeles / Magnific — Flaticon](https://www.flaticon.es/icono-gratis/portapapeles_3286169), archivo `docs/portapapeles.png` (512×512 RGBA).

- **Dock / Finder / About:** generar `AppIcon.appiconset` (hasta 1024). No full-bleed: padding tipo macOS, fondo que lea nativo (no el PNG crudo sobre transparente en el grid).
- **Menu bar:** silueta template 18 pt (`isTemplate = true`), no el glifo relleno a color. Hoy es `doc.on.clipboard`.
- **Licencia:** atribución visible en Ajustes → General, pie de «Acerca de», y en el README. Texto requerido: “Reporte iconos creados por Magnific - Flaticon” → https://www.flaticon.es/iconos-gratis/reporte

### Sonidos

- **Pegado ok** — Boop (`Tink.aiff`).
- **Error** (escritorio/Finder, sin destino, o slot vacío) — Bubble (`Pop.aiff`).
- **Guardado en slot** — Funky (`Funk.aiff`).
- Hover y peek no suenan. El toggle «Sonidos de acciones» los silencia todos.


## Antes de activar la suscripción (`LicenseConfig.isEnforced = true`)

- [x] Términos publicados y enlazados desde la landing (2026-12-07). Pendiente de Gian: confirmar plazo de reembolso (14 días) y, si quiere, ley aplicable.
- [x] `docs/privacy.html` actualizada: cuenta obligatoria, dispositivos, suscripción (Polar) y lista de espera (2026-12-07).
- Polar **sandbox** listo (2026-12-03): producto «Slots (suscripción anual)» USD 9,99/año, id `99f27cd0-3315-4929-aab1-bae79b846814`, link de checkout de prueba `https://sandbox-api.polar.sh/v1/checkout-links/polar_cl_dCBXfujt8s7ucCPK3nYEtaRg1UW4b7awezQDX1RW3Bq/redirect`. Falta: crear el webhook (después de desplegar), y repetir producto y link en producción (`polar auth login --production`) antes de poner `checkoutURL`.
- Desplegar `functions/` (ver `functions/README.md`), crear el producto y el webhook en Polar, cargar `allowlist` y poner `LicenseConfig.checkoutURL`.
- Probar con una cuenta nueva: prueba, vencimiento (bajar `TRIAL_DAYS` en el servidor), pago, cancelación, límite de 3 dispositivos y modo sin conexión.
