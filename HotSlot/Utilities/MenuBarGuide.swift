import AppKit

/// macOS no permite «fijar» un icono de la barra por API; solo guía al usuario.
enum MenuBarGuide {
    static var body: String {
        trf("Buscá el ícono de %@ arriba a la derecha, junto al reloj y el Wi‑Fi.\n\nPara que no se oculte cuando la barra está llena:\n• Mantené ⌘ (Command) y arrastrá %@ hacia la derecha, cerca del reloj: ahí macOS suele dejarlo fijo y no lo reemplaza por otros iconos.\n• O mové Wi‑Fi, Bluetooth, batería, etc. a solo Centro de control (Ajustes del Sistema → Centro de control).\n\nSiempre podés abrir el panel con el atajo (por defecto ⌘⇧V) o abriendo %@ desde Aplicaciones.", BrandDisplay.name, BrandDisplay.name, BrandDisplay.name)
    }

    @MainActor
    static func present() {
        let alert = NSAlert()
        alert.messageText = trf("Mantener %@ en la barra de menú", BrandDisplay.name)
        alert.informativeText = body
        alert.alertStyle = .informational
        alert.addButton(withTitle: tr("Entendido"))
        alert.runModal()
    }
}
