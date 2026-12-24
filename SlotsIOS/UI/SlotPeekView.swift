import SwiftUI

/// Vista previa del contenido de un slot. Es el equivalente del «peek» del Mac: acá aparece
/// sobre el menú al mantener presionado, sin gastar un toque más.
struct SlotPeekPreview: View {
    let slot: SlotRecord

    private let width: CGFloat = 320

    var body: some View {
        Group {
            switch slot.clipContent() {
            case .text(let string):
                Text(string.trimmingCharacters(in: .whitespacesAndNewlines))
                    .font(SlotsFont.regular(17))
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .multilineTextAlignment(.leading)
                    .lineLimit(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(SlotsSpace.m)
                    .frame(width: width, alignment: .topLeading)
                    .background(SlotsColor.tarjeta)
            case .image(let fileName):
                if let image = SlotImageLoader.thumbnail(fileName: fileName, maxPixel: 1200) {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFit()
                        .frame(width: width)
                        .frame(maxHeight: 420)
                        .background(SlotsColor.tarjeta)
                } else {
                    placeholder(tr("Imagen"))
                }
            case .file:
                VStack(alignment: .leading, spacing: 6) {
                    Image(systemName: "doc")
                        .font(.system(size: 44, weight: .light))
                        .foregroundStyle(SlotsColor.textoPrincipal)
                    Text(slot.clipContent()?.fileName ?? "").slotsText(17).foregroundStyle(SlotsColor.textoPrincipal).lineLimit(2)
                    Text(slot.clipContent()?.fileDetail ?? "").slotsText(13, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                }
                .padding(SlotsSpace.m)
                .frame(width: width, alignment: .leading)
                .background(SlotsColor.tarjeta)
            case .none:
                placeholder(tr("Vacío"))
            }
        }
    }

    private func placeholder(_ text: String) -> some View {
        Text(text)
            .slotsText(17)
            .foregroundStyle(SlotsColor.textoSecundario)
            .frame(width: width, height: 120)
            .background(SlotsColor.tarjeta)
    }
}

/// Hoja con el contenido completo de un texto, para leerlo entero y seleccionar partes.
struct SlotContentSheet: View {
    let slot: SlotRecord
    var onCopy: () -> Void

    @Environment(\.dismiss) private var dismiss

    private var text: String {
        if case .text(let string) = slot.clipContent() { return string }
        return ""
    }

    var body: some View {
        VStack(spacing: SlotsSpace.m) {
            SheetHeader(title: SlotCardText.spokenTitle(slot), size: 32) { dismiss() }
            ScrollView {
                Text(text)
                    .font(SlotsFont.regular(17))
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .textSelection(.enabled)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(SlotsSpace.m)
            }
            .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
            SheetPrimaryButton(title: tr("Copiar")) {
                onCopy()
                dismiss()
            }
        }
        .padding(.horizontal, SlotsSpace.m)
        .padding(.top, 28)
        .padding(.bottom, SlotsSpace.s)
        .slotsSheetStyle(detents: [.large])
    }
}
