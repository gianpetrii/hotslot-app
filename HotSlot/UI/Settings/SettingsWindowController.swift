import AppKit
import KeyboardShortcuts
import SwiftUI

/// Ventana de ajustes regular. Las apps de menú bar no reciben teclas hasta pasar a `.regular`.
final class SettingsWindowController: NSObject, NSWindowDelegate {
    /// Ventana sin marco (diseño de Dante): se queda abierta hasta que la persona la cierra con el botón, Esc o ⌘W.
    /// Clic afuera, el menú de la barra o sacar una captura no la cierran, y se puede arrastrar desde el fondo.
    private final class SettingsWindow: NSWindow {
        override var canBecomeKey: Bool { true }
        override var canBecomeMain: Bool { true }

        override func cancelOperation(_ sender: Any?) {
            _ = delegate?.windowShouldClose?(self)
        }

        override func performClose(_ sender: Any?) {
            _ = delegate?.windowShouldClose?(self)
        }
    }

    private var window: NSWindow?

    var isVisible: Bool { window?.isVisible == true }
    private var appState: AppState?
    private var onDismiss: (() -> Void)?
    private var isAnimating = false
    /// Se cerró para dar paso al tutorial: no hay que reabrir el panel detrás.
    private(set) var closedByFocusLoss = false
    private var afterDismiss: (() -> Void)?
    /// Misma posición para Ajustes, Licencia, etc. mientras el panel siga en esa pantalla.
    private var lockedPlacementFrame: NSRect?

    func show(
        appState: AppState,
        panelAnchorFrame: NSRect? = nil,
        onDismiss: @escaping () -> Void
    ) {
        self.appState = appState
        self.onDismiss = onDismiss
        closedByFocusLoss = false

        if window == nil {
            let settingsWindow = SettingsWindow(
                contentRect: NSRect(origin: .zero, size: WindowPlacement.settingsWindowSize),
                styleMask: [.borderless],
                backing: .buffered,
                defer: false
            )
            settingsWindow.title = trf("Ajustes de %@", BrandDisplay.name)
            settingsWindow.isReleasedWhenClosed = false
            settingsWindow.delegate = self
            settingsWindow.level = NSWindow.Level(rawValue: NSWindow.Level.floating.rawValue + 2)
            settingsWindow.collectionBehavior = [.canJoinAllSpaces, .fullScreenAuxiliary]
            settingsWindow.animationBehavior = .none
            // Fondo de vidrio como el del panel: la ventana deja ver el escritorio desenfocado.
            settingsWindow.isOpaque = false
            settingsWindow.backgroundColor = .clear
            settingsWindow.hasShadow = true
            settingsWindow.isMovableByWindowBackground = true
            // Sin apariencia propia: hereda la de la app (Automático, Claro u Oscuro).
            settingsWindow.contentMinSize = WindowPlacement.settingsWindowSize
            settingsWindow.contentMaxSize = WindowPlacement.settingsWindowSize
            window = settingsWindow
        }

        KeyboardShortcuts.disable(KeyboardShortcuts.Name.allShortcutNames)
        NSApp.setActivationPolicy(.regular)
        NSApp.activate(ignoringOtherApps: true)

        guard let window else { return }
        installContent(in: window)
        MainActor.assumeIsolated {
            appState.accessibilityPresentingWindow = window
            appState.isSettingsWindowVisible = true
        }

        // Ya abierta: solo se trae al frente, sin devolverla al lugar de origen si la persona la movió.
        if window.isVisible {
            window.makeKeyAndOrderFront(nil)
            NSApp.activate(ignoringOtherApps: true)
            return
        }

        let screen = panelAnchorFrame.flatMap { WindowPlacement.screenContaining($0) }
            ?? WindowPlacement.screenForMouse()
            ?? NSScreen.main
        if let screen {
            let frame: NSRect
            if let panelAnchorFrame {
                frame = WindowPlacement.utilityWindowFrame(beside: panelAnchorFrame, on: screen)
                lockedPlacementFrame = frame
            } else if let lockedPlacementFrame {
                frame = lockedPlacementFrame
            } else {
                frame = WindowPlacement.centeredFrame(
                    size: WindowPlacement.settingsWindowSize,
                    on: screen
                )
            }
            applyLockedPlacement(frame, to: window)
        }

        window.alphaValue = 0
        window.makeKeyAndOrderFront(nil)

        isAnimating = true
        WindowPlacement.fadeIn(window) { [weak self] in
            self?.isAnimating = false
            self?.schedulePlacementReassertion()
        }
    }

    private func applyLockedPlacement(_ frame: NSRect, to window: NSWindow) {
        window.setFrame(frame, display: true)
    }

    /// El scroll a Licencia puede mover el layout; volvemos a la misma posición que Ajustes.
    private func schedulePlacementReassertion() {
        guard let lockedPlacementFrame, let window else { return }
        let frame = lockedPlacementFrame
        DispatchQueue.main.async { [weak self] in
            self?.applyLockedPlacement(frame, to: window)
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { [weak self] in
            self?.applyLockedPlacement(frame, to: window)
        }
    }

    /// Sin `orderBack`: la ventana sigue visible aunque otra app o el menú bar tomen el foco.
    /// El TabView/Recorder de Ajustes usa ViewBridge; `windowShouldClose` anima el cierre para que Xcode no quede en `(lldb)` con la ventana clavada.
    func windowShouldClose(_ sender: NSWindow) -> Bool {
        guard !isAnimating else { return false }
        isAnimating = true
        teardownContent(in: sender)

        NSAnimationContext.runAnimationGroup({ context in
            context.duration = 0.18
            context.timingFunction = CAMediaTimingFunction(name: .easeIn)
            context.allowsImplicitAnimation = false
            sender.animator().alphaValue = 0
        }, completionHandler: { [weak self] in
            self?.finishDismiss(sender)
        })
        return false
    }

    /// Cierra Ajustes sin reabrir el panel y, ya cerrada, ejecuta `then`.
    func dismissForTutorial(then: @escaping () -> Void) {
        guard let window, window.isVisible else { then(); return }
        afterDismiss = then
        closedByFocusLoss = true
        _ = windowShouldClose(window)
    }

    /// Mientras otra ventana (el navegador de Google) tiene que quedar arriba, Ajustes deja de flotar.
    func setFloating(_ floating: Bool) {
        window?.level = floating ? NSWindow.Level(rawValue: NSWindow.Level.floating.rawValue + 2) : .normal
    }

    /// Trae Ajustes al frente (por ejemplo, al cerrarse la pantalla de cuenta) para que Esc y el clic afuera sigan funcionando.
    func bringToFront() {
        guard let window, window.isVisible, !isAnimating else { return }
        NSApp.activate(ignoringOtherApps: true)
        window.makeKeyAndOrderFront(nil)
    }

    /// Cierra Ajustes (botón, Esc o ⌘W) y, si venía del panel, lo vuelve a abrir.
    func close() {
        guard let window, window.isVisible else { return }
        _ = windowShouldClose(window)
    }

    private func installContent(in window: NSWindow) {
        guard let appState else { return }
        if window.contentViewController == nil {
            let hosting = NSHostingController(
                rootView: SettingsView(appState: appState).environment(appState)
            )
            hosting.safeAreaRegions = []
            window.contentViewController = hosting
        }
    }

    private func teardownContent(in window: NSWindow) {
        window.makeFirstResponder(nil)
        window.contentViewController = nil
    }

    private func finishDismiss(_ sender: NSWindow) {
        sender.orderOut(nil)
        sender.alphaValue = 1
        isAnimating = false

        MainActor.assumeIsolated {
            appState?.hotkeyManager.applyStoredShortcuts()
            appState?.noteShortcutsChanged()
            appState?.accessibilityPresentingWindow = nil
            appState?.isSettingsWindowVisible = false
            let reopen = onDismiss
            onDismiss = nil
            reopen?()
            let next = afterDismiss
            afterDismiss = nil
            next?()
        }
    }
}
