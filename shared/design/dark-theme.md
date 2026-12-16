# Tema oscuro de Slots (especificación común)

Estado: **aprobado por Gian el 2026-12-15; implementación en el Mac en curso** (rama `tema-oscuro`, versión 1.7.0); las demás plataformas lo incorporan desde el diseño. Automático por defecto: confirmado.
Valores: `shared/design/tokens.json` (claves `oscuro` y `roles`). Si hay que cambiar un valor, se cambia allí primero y se anota en `shared/CHANGELOG.md`.

## 1. Comportamiento (igual en todas las plataformas)
- **Tres modos:** Claro · Oscuro · Automático. **Por defecto: Automático** (sigue al sistema). *Confirmado por Gian.*
- **Automático no es lógica nuestra.** Lo resuelve el sistema operativo (macOS/iOS: Apariencia; Windows: modo de color de las apps; Android: tema del sistema). La app solo tiene dos paletas y obedece al sistema, incluido el cambio de noche/día **en caliente**, sin reiniciar y sin cerrar ventanas.
- **Dónde se elige:** Ajustes › General › Apariencia. La elección se guarda **solo en el dispositivo** (no se sincroniza ni va al servidor).
- **Qué cambia y qué no:**
  - Cambian: fondos, vidrio, tarjetas por defecto, textos, bordes, sombras, botones y pills.
  - **No cambian:** los colores que el usuario eligió para un slot (fondos propios, degradé de marca, imágenes), ni el ícono de la app, ni el naranja de marca como relleno.
  - Los textos sobre un slot siguen la luminancia **de su fondo** (regla que ya existe en el Mac: `prefersLightContent`), no el tema.

## 2. Paleta por roles
Las plataformas no usan los nombres viejos (`papel`, `piedra`…) para decidir colores nuevos: usan **roles**. Cada rol tiene valor claro y oscuro.

| Rol | Claro | Oscuro | Notas |
|---|---|---|---|
| `fondoBase` | `#F2F2F0` (papel) | `#0F0E0D` | Fondo de ventanas sin vidrio |
| `superficie` | `#E6E3DE` (piedra) | `#2C2A27` | Paneles y tarjetas de Ajustes. La tarjeta de slot por defecto (piedra) usa `#4A453F` en oscuro para distinguirse de Tinta y del vidrio |
| `superficieAlta` | `#FFFFFF` · 85 % | `#FFFFFF` · 10 % | Pill inactiva, botones redondos |
| `arena` | `#E7DED2` | `#2A2420` | Variante cálida de slot |
| `teclaFondo` | `#F1EDE8` | `#3A3734` | Chip de atajos |
| `textoPrincipal` | `#111111` (tinta) | `#F2F2F0` | |
| `textoSecundario` | `#5E5A56` | `#A9A39C` | |
| `textoTerciario` | `#3A3734` | `#C9C4BD` | |
| `acento` (texto/íconos) | `#E2501D` (naranja) | `#F26A3A` | El naranja base queda corto de contraste sobre superficies oscuras. La landing usa `#EE5A26` sobre fondos más oscuros; en las apps, que tienen tarjetas más claras, hace falta este |
| `acentoRelleno` | `#E2501D` | `#E2501D` | Relleno con texto blanco (insignias): igual en ambos |
| `acentoPulsado` | `#A8431A` (óxido) | `#E08A63` | |
| `pillActivaFondo` | `#111111` | `#F2F2F0` | Biblioteca activa (se invierte) |
| `pillActivaTexto` | `#FFFFFF` | `#111111` | |
| `accionPrincipalFondo` | `#1C1C1C` | `#F2F2F0` | «Guardar portapapeles», abrir panel del notch, etc. |
| `accionPrincipalTexto` | `#FFFFFF` | `#111111` | |
| `cardOscura` | `#1C1C1C` | `#151413` + borde `#FFFFFF` 10 % | Look «oscuro» elegido por el usuario; en tema oscuro es más oscuro que la superficie y necesita borde |
| `vidrioTinte` | `#F6F1EB` · 58 % | `#1E1C1A` · 66 % | Sobre el material translúcido del sistema |
| `bordeVidrio` | `#FFFFFF` · 75 % | `#FFFFFF` · 14 % | Contorno del panel/notch |
| `separador` | `#000000` · 12 % | `#FFFFFF` · 12 % | Bordes finos de controles |
| `sombra` | `#462D14` · 22 % | `#000000` · 45 % | En oscuro se apoya más en el borde que en la sombra |

Regla de oro: **ningún `#FFFFFF`/`#000000` escrito a mano en pantallas**. Todo sale de un rol. (Se permiten blanco sobre fondo de imagen/slot propio y negro de máscaras.)

### Contraste validado (WCAG, calculado)
Objetivo: texto ≥ 4,5:1, controles e íconos ≥ 3:1.

| Par (oscuro) | Contraste |
|---|---|
| textoPrincipal sobre fondoBase / superficie / cardOscura | 17,2 / 12,8 / 16,4 |
| textoSecundario sobre fondoBase / superficie / cardOscura | 7,7 / 5,7 / 7,4 |
| textoSecundario sobre arena / teclaFondo | 6,1 / 6,3 |
| textoTerciario sobre superficie | 8,3 |
| acento `#F26A3A` sobre fondoBase / superficie | 6,3 / 4,7 |
| acentoPulsado `#E08A63` sobre superficie | 5,4 |
| pill activa: `#111111` sobre `#F2F2F0` | 16,9 |

Atención heredada del tema claro: **blanco sobre naranja `#E2501D` da 3,9:1** (sobre `#EE5A26`, 3,4:1): solo para texto grande/negrita (insignias con números). No usarlo para texto chico. Con la opción «Aumentar contraste» del sistema, usar `acentoPulsado` como relleno (4,7:1).

## 3. Reglas de diseño
- **Vidrio:** usar el material translúcido oscuro del sistema debajo del `vidrioTinte` oscuro. El contorno claro de 2 px del tema claro pasa a 1 px de `bordeVidrio`.
- **Sombras:** en oscuro son casi invisibles; reforzar con borde fino (`separador`). El realce de hover (sombra + 2 % de escala) se mantiene, con la sombra oscura.
- **Imágenes y miniaturas:** no se tiñen. Sus marcos usan `separador`.
- **Íconos:** de menú/barra de estado en modo plantilla (el sistema los tiñe). Ícono de app y logo no cambian.
- **Pantalla de inicio (splash) y tutorial:** degradé de marca igual; los fondos neutros usan `fondoBase`.
- **Estados:** deshabilitado = 35 % de opacidad en ambos temas (ya es así).
- **Foco/selección:** anillo con `acento`.

## 4. Plan en el Mac (1.7.0)
Estado actual: la app **fuerza modo claro** (`NSApp.appearance = .aqua` en `AppDelegate.swift` y en `SettingsWindowController.swift`), tiene ~180 usos de los tokens `SlotsColor` (tinta 103, textoSecundario 70, naranja 47, teclaFondo 20, cardOscura 8…) y 19 archivos con blancos/negros escritos a mano.

**Fase 0 · Capa semántica (sin cambio visual).**
- Reemplazar `SlotsColor` por colores dinámicos (claro/oscuro) basados en los roles de arriba, vía `NSColor(name:dynamicProvider:)` o *color sets* del catálogo de assets con apariencias Any/Dark. Mantener los nombres actuales como alias para no romper código.
- Separar los dos usos de `tinta`: **texto** (→ `textoPrincipal`) y **fondo oscuro** (→ `pillActivaFondo`/`accionPrincipalFondo`). Es la parte delicada: hay que auditar los 103 usos uno por uno.

**Fase 1 · Apariencia y Ajustes.** Quitar `.aqua` forzado; agregar el selector Claro/Oscuro/Automático (por defecto Automático; guardar en `UserDefaults`; aplicar `NSApp.appearance = nil` para seguir al sistema). Verificar el cambio en caliente.

**Fase 2 · Panel principal y notch.** `PanelView`, `SlotGridView`, `PanelLibraryBar`, `PanelHeaderBlock`, `HistoryListView`, `ClipRowView`, `PanelModalOverlay`, `PanelFloatingLibraryTrash`, `BackdropController`, `HotSlotDesign` (cromado del panel), `NotchShelfView`, `NotchGlassShape`, `NotchNotice`, `ToastView`, `ClipThumbnailView`. Vidrio: cambiar el material y el `vidrioTinte`.

**Fase 3 · Ventanas secundarias.** `SettingsView` + `SettingsKit`, `AccountCardView`, `AccountWindowController`, `LicenseLockView`, `LaunchSplashController`, `TutorialView` + `TutorialMockPanel`.

**Fase 4 · QA** (ver §6) y capturas claro/oscuro de cada pantalla. Release 1.7.0.

Esfuerzo estimado: Fase 0–1 medio día; Fase 2–3 de 2 a 3 días por la cantidad de pantallas; Fase 4 un día. Riesgos: el doble uso de `tinta`; contraste de textos sobre slots con color propio; el vidrio del notch (forma custom).

## 5. Guía para las otras plataformas
Implementar **desde el primer día** con tema claro y oscuro; no dejar el oscuro «para después».
- **iOS (SwiftUI):** *color sets* Any/Dark en el catálogo de assets a partir de los roles; seguir `ColorScheme` del sistema; selector en Ajustes con el mismo texto. Puede compartir con el Mac los hex de `tokens.json`, no el código.
- **Android (Compose/Material 3):** esquema claro y oscuro propios con los roles (desactivar «dynamic color» para no perder la marca); `values-night` si se usan recursos XML; seguir el tema del sistema por defecto; selector propio en Ajustes.
- **Windows (WinUI 3 / el stack que se elija):** diccionarios de recursos `Light` y `Dark` con los roles; seguir `ApplicationTheme` y escuchar el cambio de color del sistema; Mica/Acrylic oscuro como vidrio; respetar «alto contraste».
- **Web/landing:** **ya tiene** modo oscuro (`prefers-color-scheme` + botón sol/luna que guarda la elección). Sus valores oscuros son la referencia de esta paleta; mantenerlos alineados con `tokens.json`. La landing usa un interruptor de dos estados (día/noche) que arranca en el modo del sistema, equivalente a «Automático» hasta que la persona elige.
- **En todas:** mismos tres modos, mismo texto en Ajustes («Apariencia: Automático / Claro / Oscuro»), preferencia local, cambio en caliente.

## 6. Checklist de QA común
1. Cambiar el modo del sistema con la app abierta: todo se actualiza sin reiniciar.
2. Cada pantalla en claro y en oscuro: capturas lado a lado.
3. Texto legible (≥ 4,5:1) sobre fondo, superficies y slots con colores propios y con imagen.
4. Pills, botones redondos, insignias y estados (hover, activo, deshabilitado, foco).
5. Vidrio y contornos sobre fondos de escritorio claros y oscuros.
6. Selector de Apariencia: las tres opciones, persistencia al reiniciar.
7. «Aumentar contraste» y «Reducir transparencia» del sistema.
8. Ningún `#FFFFFF`/`#000000` suelto (búsqueda en el código).

## 7. Decisiones abiertas (Gian)
- ¿Automático por defecto? (propuesto: sí)
- ¿Acento más claro `#F0663A` en oscuro? (propuesto: sí, por contraste)
