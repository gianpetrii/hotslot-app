import SwiftUI

/// Formulario de nueva biblioteca (popover / overlay del panel).
struct NewLibraryFormView: View {
    @Binding var name: String
    let onCancel: () -> Void
    let onCreate: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            Text(tr("Nueva biblioteca"))
                .font(SlotsFont.tituloCard)

            TextField(tr("Nombre"), text: $name)
                .textFieldStyle(.roundedBorder)
                .font(SlotsFont.textoUI)

            HStack {
                Spacer()
                Button(tr("Cancelar"), action: onCancel)
                    .buttonStyle(SlotsSecondaryButtonStyle())
                Button(tr("Crear biblioteca"), action: onCreate)
                    .buttonStyle(SlotsPrimaryButtonStyle())
                    .keyboardShortcut(.defaultAction)
                    .disabled(name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
        }
        .padding(SlotsSpace.l)
        .frame(width: 320)
    }
}
