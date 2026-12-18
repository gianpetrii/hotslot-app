#if os(macOS)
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
        apply(animated: true)
    }

    /// Aplica la preferencia a toda la app. Las ventanas sin apariencia propia la heredan y se actualizan en caliente.
    /// Con `animated`, las ventanas visibles se funden del tema anterior al nuevo en vez de saltar.
    static func apply(animated: Bool = false) {
        let snapshots = animated ? captureSnapshots() : []
        switch preference {
        case .light: NSApp.appearance = NSAppearance(named: .aqua)
        case .dark: NSApp.appearance = NSAppearance(named: .darkAqua)
        case nil: NSApp.appearance = nil
        }
        guard !snapshots.isEmpty else { return }
        // Un instante para que cada ventana dibuje con el tema nuevo debajo de la foto del anterior.
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.03) {
            NSAnimationContext.runAnimationGroup({ context in
                context.duration = 0.35
                context.timingFunction = CAMediaTimingFunction(name: .easeInEaseOut)
                snapshots.forEach { $0.animator().alphaValue = 0 }
            }, completionHandler: {
                snapshots.forEach { $0.removeFromSuperview() }
            })
        }
    }

    /// Una foto de cada ventana visible, puesta encima de su contenido.
    private static func captureSnapshots() -> [NSView] {
        var views: [NSView] = []
        for window in NSApp.windows where window.isVisible && window.alphaValue > 0.01 {
            guard let content = window.contentView, content.bounds.width > 0,
                  let rep = content.bitmapImageRepForCachingDisplay(in: content.bounds) else { continue }
            content.cacheDisplay(in: content.bounds, to: rep)
            let image = NSImage(size: content.bounds.size)
            image.addRepresentation(rep)
            let view = NSImageView(frame: content.bounds)
            view.image = image
            view.imageScaling = .scaleAxesIndependently
            view.autoresizingMask = [.width, .height]
            view.wantsLayer = true
            content.addSubview(view, positioned: .above, relativeTo: nil)
            views.append(view)
        }
        return views
    }
}
#endif
