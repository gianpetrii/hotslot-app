import AppKit

/// Apariencia de la app: Automático (sigue al sistema), Claro u Oscuro.
/// Automático lo resuelve macOS, incluido el cambio de noche y día con la app abierta.
/// Se guarda solo en este dispositivo. Ver `shared/design/dark-theme.md`.
enum AppAppearance: String, CaseIterable {
    case light
    case dark

    /// Preferencia guardada; `nil` = Automático.
    static var preference: AppAppearance? {
        AppSettings.load().appearance.flatMap(AppAppearance.init(rawValue:))
    }

    /// `nil` vuelve a seguir el modo del sistema.
    static func choose(_ preference: AppAppearance?) {
        var settings = AppSettings.load()
        settings.appearance = preference?.rawValue
        settings.save()
        apply()
    }

    /// Aplica la preferencia a toda la app. Las ventanas sin apariencia propia la heredan y se actualizan en caliente.
    static func apply() {
        switch preference {
        case .light: NSApp.appearance = NSAppearance(named: .aqua)
        case .dark: NSApp.appearance = NSAppearance(named: .darkAqua)
        case nil: NSApp.appearance = nil
        }
    }
}
