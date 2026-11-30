import SwiftUI

struct DeleteLibraryFormView: View {
    let libraryName: String
    @Binding var dontAskAgain: Bool
    let onCancel: () -> Void
    let onDelete: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            Text(tr("Eliminar biblioteca"))
                .font(SlotsFont.tituloCard)

            Text(trf("«%@» y sus 5 slots se borran. Esta acción no se puede deshacer.", libraryName))
                .font(SlotsFont.textoUI)
                .foregroundStyle(SlotsColor.textoSecundario)
                .fixedSize(horizontal: false, vertical: true)

            Toggle(tr("No volver a preguntar"), isOn: $dontAskAgain)
                .toggleStyle(.checkbox)
                .font(SlotsFont.textoUI)
                .foregroundStyle(SlotsColor.textoSecundario)
                .help(tr("Se puede volver a activar en Ajustes → General"))

            HStack {
                Spacer()
                Button(tr("Cancelar"), action: onCancel)
                    .buttonStyle(SlotsSecondaryButtonStyle())
                    .keyboardShortcut(.cancelAction)
                Button(tr("Eliminar"), role: .destructive, action: onDelete)
                    .buttonStyle(SlotsPrimaryButtonStyle())
                    .keyboardShortcut(.defaultAction)
            }
        }
        .padding(SlotsSpace.l)
        .frame(width: 340)
    }
}
