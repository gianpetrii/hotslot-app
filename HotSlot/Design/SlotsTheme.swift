import SwiftUI

extension Color {
    init(slotsHex hex: UInt32, opacity: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: opacity
        )
    }
}

extension Color {
    /// Color que cambia solo con la apariencia (claro/oscuro) de la ventana donde se dibuja.
    /// Valores en `shared/design/tokens.json` (claves `claro` y `oscuro` de cada rol).
    static func slotsDynamic(
        light: UInt32, lightOpacity: Double = 1,
        dark: UInt32, darkOpacity: Double = 1
    ) -> Color {
        Color(nsColor: NSColor(name: nil) { appearance in
            let isDark = appearance.bestMatch(from: [.darkAqua, .aqua]) == .darkAqua
            let hex = isDark ? dark : light
            return NSColor(
                srgbRed: CGFloat((hex >> 16) & 0xFF) / 255,
                green: CGFloat((hex >> 8) & 0xFF) / 255,
                blue: CGFloat(hex & 0xFF) / 255,
                alpha: isDark ? darkOpacity : lightOpacity
            )
        })
    }
}

/// Paleta de Slots por **roles**. Cada rol tiene valor claro y oscuro (ver `shared/design/dark-theme.md`).
/// Regla: en pantallas no se escribe `Color.white` ni `Color.black` a mano, salvo sobre el fondo propio de un slot o una imagen.
enum SlotsColor {
    // MARK: Colores fijos (no cambian con el tema)
    /// Naranja de marca como **relleno** (insignias, botón principal naranja). Para texto/íconos de acento usar `acento`.
    static let naranja = Color(slotsHex: 0xE2501D)
    /// Tinta fija `#111111`: texto sobre fondos que siguen siendo claros en ambos temas (colores de slot elegidos por la persona).
    /// Para texto de pantallas usar `textoPrincipal`.
    static let tinta = Color(slotsHex: 0x111111)
    static let cardOscura = Color.slotsDynamic(light: 0x1C1C1C, dark: 0x151413)

    // MARK: Fijos para fondos que no cambian con el tema (colores de slot elegidos por la persona, placas blancas)
    static let tintaSecundaria = Color(slotsHex: 0x5E5A56)
    static let teclaFondoClaro = Color(slotsHex: 0xF1EDE8)

    // MARK: Slot vacío y bordes
    static let slotVacio = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.28, dark: 0xFFFFFF, darkOpacity: 0.05)
    static let slotVacioHover = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.6, dark: 0xFFFFFF, darkOpacity: 0.10)
    static let bordeDiscontinuo = Color.slotsDynamic(light: 0x000000, lightOpacity: 0.22, dark: 0xFFFFFF, darkOpacity: 0.24)
    /// Borde de 1 px para cards oscuras: en tema oscuro se separan del fondo.
    static let bordeCardOscura = Color.slotsDynamic(light: 0x000000, lightOpacity: 0, dark: 0xFFFFFF, darkOpacity: 0.12)

    // MARK: Texto
    static let textoPrincipal = Color.slotsDynamic(light: 0x111111, dark: 0xF2F2F0)
    static let textoSecundario = Color.slotsDynamic(light: 0x5E5A56, dark: 0xA9A39C)
    static let textoTerciario = Color.slotsDynamic(light: 0x3A3734, dark: 0xC9C4BD)
    /// Naranja para texto e íconos (más claro en oscuro por contraste).
    static let acento = Color.slotsDynamic(light: 0xE2501D, dark: 0xF26A3A)
    static let oxido = Color.slotsDynamic(light: 0xA8431A, dark: 0xE08A63)

    // MARK: Superficies
    static let papel = Color.slotsDynamic(light: 0xF2F2F0, dark: 0x0F0E0D)
    /// Fondo predeterminado de las cards de slot.
    static let piedra = Color.slotsDynamic(light: 0xE6E3DE, dark: 0x4A453F)
    static let arena = Color.slotsDynamic(light: 0xE7DED2, dark: 0x2A2420)
    static let teclaFondo = Color.slotsDynamic(light: 0xF1EDE8, dark: 0x3A3734)
    /// Pill inactiva, botones redondos, controles sobre el vidrio.
    static let superficieAlta = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.85, dark: 0xFFFFFF, darkOpacity: 0.10)
    /// El vidrio del notch desenfoca lo que hay detrás de la pantalla (no solo la ventana): en oscuro necesita más tinte para no verse gris.
    static let vidrioNotch = Color.slotsDynamic(light: 0xF6F1EB, lightOpacity: 0.58, dark: 0x262422, darkOpacity: 0.94)
    /// Gris medido del panel en oscuro; el notch lo usa sólido para verse igual sobre cualquier fondo.
    static let fondoNotchOscuro = Color(slotsHex: 0x1F1F1D)
    /// Botones redondos del notch (+ y flechas): más contraste que sobre el panel porque el vidrio del notch es más oscuro.
    static let botonNotchFondo = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.85, dark: 0xFFFFFF, darkOpacity: 0.16)
    static let botonNotchBorde = Color.slotsDynamic(light: 0x000000, lightOpacity: 0.12, dark: 0xFFFFFF, darkOpacity: 0.28)
    static let botonNotchIcono = Color.slotsDynamic(light: 0x5E5A56, dark: 0xF2EFEA)
    /// Pastilla de atajo/cruz sobre cards con color propio o imagen: clara en tema claro, oscura en tema oscuro.
    static let chipSobreColor = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.92, dark: 0x1E1C1A, darkOpacity: 0.78)
    static let chipSobreArena = Color.slotsDynamic(light: 0xF1EDE8, dark: 0x1E1C1A, darkOpacity: 0.78)
    static let chipTintaSobreColor = Color.slotsDynamic(light: 0x5E5A56, dark: 0xD9D4CD)
    static let vidrioTinte = Color.slotsDynamic(light: 0xF6F1EB, lightOpacity: 0.58, dark: 0x1E1C1A, darkOpacity: 0.66)

    /// Campo de búsqueda y controles translúcidos sobre el vidrio.
    static let campo = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.6, dark: 0xFFFFFF, darkOpacity: 0.08)
    static let campoBorde = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.8, dark: 0xFFFFFF, darkOpacity: 0.10)
    /// Chip o botón redondo discreto (atajos, cerrar, filtros).
    static let chip = Color.slotsDynamic(light: 0x000000, lightOpacity: 0.07, dark: 0xFFFFFF, darkOpacity: 0.10)
    /// Fila del historial: reposo, primera, resaltada con teclado y con el mouse encima.
    static let filaReposo = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.55, dark: 0xFFFFFF, darkOpacity: 0.06)
    static let filaPrimera = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.92, dark: 0xFFFFFF, darkOpacity: 0.09)
    static let filaResaltada = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.95, dark: 0xFFFFFF, darkOpacity: 0.14)
    /// Botón flotante sobre una miniatura o fila (fijar).
    static let fondoElevado = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.92, dark: 0x3A3836)

    /// Card de Ajustes y de cuenta.
    static let tarjeta = Color.slotsDynamic(light: 0xFFFFFF, dark: 0x2C2A27)
    /// Opción elegida en un control segmentado y botones de paso.
    static let opcionActiva = Color.slotsDynamic(light: 0xFFFFFF, dark: 0x57534E)
    /// Nota informativa fuera de las cards.
    static let notaFondo = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.5, dark: 0xFFFFFF, darkOpacity: 0.05)

    // MARK: Controles
    /// Biblioteca activa (se invierte en oscuro).
    static let pillActivaFondo = Color.slotsDynamic(light: 0x111111, dark: 0xF2F2F0)
    static let pillActivaTexto = Color.slotsDynamic(light: 0xFFFFFF, dark: 0x111111)
    /// Botón principal («Guardar portapapeles», abrir panel del notch, «Continuar»…).
    static let accionFondo = Color.slotsDynamic(light: 0x1C1C1C, dark: 0xF2F2F0)
    static let accionTexto = Color.slotsDynamic(light: 0xFFFFFF, dark: 0x111111)

    // MARK: Bordes y sombras
    static let separador = Color.slotsDynamic(light: 0x000000, lightOpacity: 0.12, dark: 0xFFFFFF, darkOpacity: 0.12)
    static let bordeVidrio = Color.slotsDynamic(light: 0xFFFFFF, lightOpacity: 0.75, dark: 0xFFFFFF, darkOpacity: 0.14)
    static let sombra = Color.slotsDynamic(light: 0x462D14, lightOpacity: 0.22, dark: 0x000000, darkOpacity: 0.45)
}

enum SlotsFont {
    static func tituloPantalla(_ compacto: Bool = false) -> Font {
        .custom("InterTight-Medium", size: compacto ? 44 : 64)
    }

    static let tituloHistorial = Font.custom("InterTight-Medium", size: 22)
    static let tituloCard = Font.custom("InterTight-Medium", size: 26)
    static let textoUI = Font.custom("InterTight-Regular", size: 15)
    static let etiqueta = Font.custom("InterTight-Medium", size: 12)
}

enum SlotsSpace {
    static let xs: CGFloat = 4
    static let s: CGFloat = 8
    static let m: CGFloat = 16
    static let l: CGFloat = 24
    static let xl: CGFloat = 32
    static let entreCards: CGFloat = 8
    static let paddingPanel: CGFloat = 32
}

enum SlotsRadius {
    static let card: CGFloat = 20
    static let ventana: CGFloat = 32
    static let chip: CGFloat = 8
    static let controlAlto: CGFloat = 48
}

/// Botón de acción principal en avisos del panel (el de la derecha).
struct SlotsPrimaryButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(SlotsFont.textoUI)
            .foregroundStyle(.white)
            .padding(.horizontal, 16)
            .frame(height: 32)
            .background {
                Capsule(style: .continuous)
                    .fill(SlotsColor.naranja.opacity(configuration.isPressed ? 0.8 : 1))
            }
            .opacity(isEnabled ? 1 : 0.45)
            .contentShape(Capsule(style: .continuous))
    }
}

/// Botón secundario (Cancelar) junto a `SlotsPrimaryButtonStyle`.
struct SlotsSecondaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(SlotsFont.textoUI)
            .foregroundStyle(SlotsColor.tinta)
            .padding(.horizontal, 16)
            .frame(height: 32)
            .background {
                Capsule(style: .continuous)
                    .fill(SlotsColor.teclaFondo.opacity(configuration.isPressed ? 0.7 : 1))
            }
            .contentShape(Capsule(style: .continuous))
    }
}
