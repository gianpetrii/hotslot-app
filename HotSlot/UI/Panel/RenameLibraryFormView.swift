import SwiftUI

struct RenameLibraryFormView: View {
    @Binding var name: String
    let onCancel: () -> Void
    let onSave: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            Text(tr("Renombrar biblioteca"))
                .font(SlotsFont.tituloCard)

            TextField(tr("Nombre"), text: $name)
                .textFieldStyle(.roundedBorder)
                .font(SlotsFont.textoUI)

            HStack {
                Spacer()
                Button(tr("Cancelar"), action: onCancel)
                    .buttonStyle(SlotsSecondaryButtonStyle())
                Button(tr("Guardar"), action: onSave)
                    .buttonStyle(SlotsPrimaryButtonStyle())
                    .keyboardShortcut(.defaultAction)
                    .disabled(name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
        }
        .padding(SlotsSpace.l)
        .frame(width: 320)
    }
}
