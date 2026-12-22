import AppKit
import SwiftUI

/// Botón para cerrar Ajustes y volver al panel. Esc y ⌘W hacen lo mismo.
struct SettingsCloseButton: View {
    let action: () -> Void
    @State private var isHovering = false

    var body: some View {
        Button(action: action) {
            Image(systemName: "xmark")
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(SlotsColor.textoPrincipal)
                .frame(width: 30, height: 30)
                .background(Circle().fill(isHovering ? SlotsColor.superficieAlta : SlotsColor.chip))
        }
        .buttonStyle(.plain)
        .onHover { isHovering = $0 }
        .help(tr("Cerrar (Esc)"))
        .keyboardShortcut("w", modifiers: .command)
    }
}
