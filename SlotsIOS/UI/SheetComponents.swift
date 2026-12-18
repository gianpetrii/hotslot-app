import SwiftUI

extension SlotsColor {
    static let rosado = Color.slotsDynamic(light: 0xFFE3D7, dark: 0x3D1F14)
    static let rosadoTexto = Color.slotsDynamic(light: 0xA3330A, dark: 0xFF9B7A)
    static let naranjaClaro = Color.slotsDynamic(light: 0xF2804F, dark: 0xA8431A)
}

/// Etiqueta chica sobre un campo («Tipo», «Nombre de la tarjeta»…).
struct FieldLabel: View {
    let text: String

    var body: some View {
        Text(text)
            .slotsText(13)
            .foregroundStyle(SlotsColor.textoSecundario)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// Título de hoja con botón de cerrar (×).
struct SheetHeader: View {
    let title: String
    var size: CGFloat = 44
    let onClose: () -> Void

    var body: some View {
        HStack {
            Text(title)
                .slotsText(size, tracking: -0.04, lineHeight: 1)
                .foregroundStyle(SlotsColor.textoPrincipal)
                .lineLimit(1)
                .minimumScaleFactor(0.7)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: SlotsSpace.s)
            Button(action: onClose) {
                Image(systemName: "xmark")
                    .font(.system(size: 14, weight: .medium))
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .frame(width: 48, height: 48)
                    .background(SlotsColor.botonSecundario, in: Circle())
            }
            .accessibilityLabel(tr("Cerrar"))
        }
    }
}

/// Botón principal de las hojas: negro, con la flecha en un círculo blanco.
struct SheetPrimaryButton: View {
    let title: String
    let action: () -> Void
    @Environment(\.isEnabled) private var isEnabled

    var body: some View {
        Button(action: action) {
            HStack {
                Text(title).slotsText(18)
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .frame(width: 48, height: 48)
                    .background(SlotsColor.tarjeta, in: Circle())
            }
            .foregroundStyle(SlotsColor.accionTexto)
            .padding(.leading, 24)
            .padding(.trailing, 8)
            .frame(height: 64)
            .background(SlotsColor.accionFondo, in: Capsule())
            .opacity(isEnabled ? 1 : 0.35)
        }
        .buttonStyle(.plain)
    }
}

/// Campo de texto blanco redondeado. Con foco marca el borde en negro.
struct SheetTextField: View {
    let placeholder: String
    @Binding var text: String
    var isFocused: Bool
    var keyboard: UIKeyboardType = .default

    var body: some View {
        TextField(placeholder, text: $text)
            .font(SlotsFont.medium(18))
            .foregroundStyle(SlotsColor.textoPrincipal)
            .keyboardType(keyboard)
            .padding(.horizontal, 18)
            .frame(height: 56)
            .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous)
                    .strokeBorder(SlotsColor.textoPrincipal, lineWidth: 2)
                    .opacity(isFocused ? 1 : 0)
            }
    }
}

/// Card oscura «En tu portapapeles». No muestra el contenido: leerlo dispara el aviso de pegado del sistema.
struct ClipboardCard: View {
    let actionTitle: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text(tr("En tu portapapeles")).foregroundStyle(SlotsColor.textoSobreOscuro)
                    Spacer()
                    Text(actionTitle).foregroundStyle(SlotsColor.naranjaClaro)
                }
                .slotsText(13)
                Text(tr("Tenés algo copiado"))
                    .slotsText(22, tracking: -0.02, lineHeight: 1.1)
                    .foregroundStyle(SlotsColor.accionTexto)
            }
            .padding(SlotsSpace.m)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(SlotsColor.accionFondo, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(trf("En tu portapapeles: tenés algo copiado. %@", actionTitle))
    }
}

/// Pills para elegir biblioteca dentro de una hoja, con «+» para crear una.
struct LibraryPicker: View {
    let libraries: [Library]
    @Binding var selection: UUID
    let onAdd: () -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: SlotsSpace.s) {
                ForEach(libraries) { library in
                    let isSelected = library.id == selection
                    Button { selection = library.id } label: {
                        Text(library.name)
                            .slotsText(14)
                            .foregroundStyle(isSelected ? SlotsColor.pillActivaTexto : SlotsColor.textoPrincipal)
                            .padding(.horizontal, 16)
                            .frame(height: 40)
                            .background(isSelected ? SlotsColor.pillActivaFondo : SlotsColor.pillInactiva, in: Capsule())
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
                }
                Button(action: onAdd) {
                    Image(systemName: "plus")
                        .font(.system(size: 13, weight: .medium))
                        .foregroundStyle(SlotsColor.textoTerciario)
                        .frame(width: 40, height: 40)
                        .overlay {
                            Circle().strokeBorder(SlotsColor.bordePunteado, style: StrokeStyle(lineWidth: 1.5, dash: [4, 3]))
                        }
                }
                .accessibilityLabel(tr("Nueva biblioteca"))
            }
        }
    }
}

extension View {
    /// Presentación común de las hojas: fondo papel, esquinas de 34 y manija.
    func slotsSheetStyle(detents: Set<PresentationDetent> = [.large]) -> some View {
        presentationDetents(detents)
            .presentationDragIndicator(.visible)
            .presentationBackground(SlotsColor.papel)
            .presentationCornerRadius(34)
                }
}
