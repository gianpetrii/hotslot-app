import SwiftUI
import UIKit

/// Apariencia de la app: Automático (sigue al sistema), Claro u Oscuro.
/// Automático lo resuelve iOS, incluido el cambio de día y noche con la app abierta.
/// Se guarda solo en este dispositivo. Ver `shared/design/dark-theme.md`.
enum AppearanceMode: String, CaseIterable, Identifiable {
    case system, light, dark

    var id: String { rawValue }

    var title: String {
        switch self {
        case .system: "Automático"
        case .light: "Claro"
        case .dark: "Oscuro"
        }
    }

    var style: UIUserInterfaceStyle {
        switch self {
        case .system: .unspecified
        case .light: .light
        case .dark: .dark
        }
    }

    static let storageKey = "slots.appearance"

    static var current: AppearanceMode {
        AppearanceMode(rawValue: UserDefaults.standard.string(forKey: storageKey) ?? "") ?? .system
    }

    /// Aplica la elección a todas las ventanas (las hojas la heredan). `.unspecified` vuelve a seguir al sistema.
    @MainActor static func apply(_ mode: AppearanceMode = .current, animated: Bool = false) {
        for scene in UIApplication.shared.connectedScenes {
            guard let windowScene = scene as? UIWindowScene else { continue }
            for window in windowScene.windows {
                let change = { window.overrideUserInterfaceStyle = mode.style }
                if animated {
                    UIView.transition(with: window, duration: 0.3, options: .transitionCrossDissolve, animations: change)
                } else {
                    change()
                }
            }
        }
    }
}
