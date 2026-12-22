import AppKit
import SwiftUI

/// Panel flotante NSPanel con animaciones estilo Spotlight.
@MainActor
final class PanelController: NSWindowController, NSWindowDelegate {
    private let appState: AppState
    private let backdrop = BackdropController()
    private var keyMonitor: Any?
    private var mouseMonitor: Any?
    private var appSwitchObserver: NSObjectProtocol?
    private var isAnimating = false
    private var openGeneration = 0
    private var targetFrame: NSRect = .zero

    var isVisible: Bool {
        window?.isVisible == true
    }

    /// Posición del panel para colocar Ajustes al lado (frame en pantalla si está visible).
    var anchorFrameForUtilityWindows: NSRect? {
        if let window, window.isVisible { return window.frame }
        guard targetFrame.width > 1, targetFrame.height > 1 else { return nil }
        return targetFrame
    }

    init(appState: AppState) {
        self.appState = appState

        let panel = FloatingPanel(
            contentRect: NSRect(x: 0, y: 0, width: HotSlotDesign.panelWidth, height: HotSlotDesign.panelWindowHeight),
            styleMask: [.nonactivatingPanel, .fullSizeContentView],
            backing: .buffered,
            defer: false
        )

        super.init(window: panel)

        let hosting = NSHostingController(rootView: PanelView(appState: appState, panelController: self))
        hosting.sizingOptions = []
        hosting.safeAreaRegions = []
        hosting.view.wantsLayer = true
        hosting.view.layer?.backgroundColor = NSColor.clear.cgColor
        hosting.view.layer?.masksToBounds = false
        panel.contentViewController = hosting
        panel.isFloatingPanel = true
        panel.level = NSWindow.Level(rawValue: NSWindow.Level.floating.rawValue + 1)
        panel.collectionBehavior = [.canJoinAllSpaces, .fullScreenAuxiliary]
        panel.titleVisibility = .hidden
        panel.titlebarAppearsTransparent = true
        panel.isMovableByWindowBackground = false
        panel.backgroundColor = .clear
        panel.isOpaque = false
        panel.hasShadow = false
        panel.isReleasedWhenClosed = false
        panel.hidesOnDeactivate = false
        panel.delegate = self

        setupKeyMonitor()

        // Si el usuario se pasa a otra app (⌘Tab, Dock…) con el panel abierto, se cierra sin robarle el foco.
        appSwitchObserver = NSWorkspace.shared.notificationCenter.addObserver(
            forName: NSWorkspace.didActivateApplicationNotification,
            object: nil,
            queue: .main
        ) { [weak self] notification in
            MainActor.assumeIsolated {
                guard let self, self.isVisible, !self.isAnimating,
                      !self.appState.isSettingsWindowVisible,
                      let app = notification.userInfo?[NSWorkspace.applicationUserInfoKey] as? NSRunningApplication,
                      app.bundleIdentifier != Bundle.main.bundleIdentifier else { return }
                self.hide(animated: true, returningTo: nil)
            }
        }
        setupMouseMonitor()
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) no soportado")
    }

    func show() {
        guard let window else { return }
        if isVisible { return }
        isAnimating = false

        let screen = WindowPlacement.screenForMouse() ?? NSScreen.main
        guard let screen else { return }

        targetFrame = WindowPlacement.centeredFrame(
            size: NSSize(width: HotSlotDesign.panelWidth, height: HotSlotDesign.panelWindowHeight),
            on: screen
        )
        backdrop.show(on: screen) { [weak self] in
            guard let self else { return }
            guard !self.appState.isSettingsWindowVisible else { return }
            self.hide(animated: true, returningTo: self.appState.focusTracker.pasteDestination())
        }

        openGeneration += 1
        let generation = openGeneration
        appState.panelBodyRevealed = false

        // Ventana ya del tamaño final y transparente: el redondeo lo dibuja la tarjeta.
        window.setFrame(targetFrame, display: true)
        window.alphaValue = 0
        NSApp.activate(ignoringOtherApps: true)
        window.makeKeyAndOrderFront(nil)

        isAnimating = true
        appState.isPanelVisible = true
        appState.clipboardService.pollNow()
        UsageEventLog.shared.record("panel_abrir", screen: "mac_panel")

        NSAnimationContext.runAnimationGroup({ context in
            context.duration = 0.08
            context.timingFunction = CAMediaTimingFunction(name: .easeOut)
            window.animator().alphaValue = 1
        }, completionHandler: { [weak self] in
            guard let self, generation == self.openGeneration else { return }
            self.isAnimating = false
            MenuBarHint.presentIfNeeded()
        })
    }

    /// `returningTo`: app donde estaba la persona. Al cerrar se le devuelve el foco, para que siga escribiendo
    /// (y pueda pegar con ⌘V) justo en el campo donde estaba.
    func hide(animated: Bool = true, returningTo app: NSRunningApplication? = nil, completion: (() -> Void)? = nil) {
        guard let window, isVisible else {
            completion?()
            return
        }
        let finish = { [weak self] in
            if let app, !app.isTerminated, self?.appState.isSettingsWindowVisible != true { app.activate() }
            completion?()
        }

        openGeneration += 1
        appState.libraryDrag = nil
        appState.pendingNewSlot = nil
        if appState.isInlineEditing {
            appState.endInlineEdit(save: true)
        }
        appState.isPanelVisible = false
        appState.panelBodyRevealed = false
        UsageEventLog.shared.record("panel_cerrar", screen: "mac_panel")

        guard animated else {
            window.orderOut(nil)
            backdrop.hide()
            finish()
            return
        }

        isAnimating = true
        var shrinkFrame = targetFrame.insetBy(dx: HotSlotDesign.closeScaleInset, dy: HotSlotDesign.closeScaleInset)
        shrinkFrame.origin.y += HotSlotDesign.closeSlideOffset

        backdrop.hide()

        NSAnimationContext.runAnimationGroup { context in
            context.duration = HotSlotDesign.closeDuration
            context.timingFunction = HotSlotDesign.closeTiming
            context.allowsImplicitAnimation = true
            window.animator().alphaValue = 0
            window.animator().setFrame(shrinkFrame, display: true)
        } completionHandler: { [weak self] in
            guard let self else { return }
            window.orderOut(nil)
            self.isAnimating = false
            finish()
        }
    }

    func toggle() {
        if isVisible { hide() } else { show() }
    }

    // MARK: - NSWindowDelegate

    func windowDidResignKey(_ notification: Notification) {
        if appState.isInlineEditing {
            appState.endInlineEdit(save: true)
        }
    }

    private func setupKeyMonitor() {
        keyMonitor = NSEvent.addLocalMonitorForEvents(matching: .keyDown) { [weak self] event in
            guard let self, self.isVisible else { return event }
            if self.appState.isInlineEditing {
                if event.keyCode == 53 { // Esc: cancelar
                    self.appState.endInlineEdit(save: false)
                    window?.makeFirstResponder(nil)
                    return nil
                }
                if event.keyCode == 36 || event.keyCode == 76 { // Return / Enter: guardar
                    self.appState.endInlineEdit(save: true)
                    window?.makeFirstResponder(nil)
                    return nil
                }
            }
            let isCommandOnly = event.modifierFlags.intersection(.deviceIndependentFlagsMask) == .command
            let hasModalOpen = self.appState.isNewLibraryFormPresented
                || self.appState.renameLibraryTarget != nil
                || self.appState.deleteLibraryConfirmation != nil
            if isCommandOnly, !hasModalOpen {
                if event.keyCode == 45 { // ⌘N: slot nuevo
                    if self.appState.isInlineEditing { self.appState.endInlineEdit(save: true) }
                    self.appState.createSlotAndEditName()
                    return nil
                }
                if event.keyCode == 9, self.appState.pendingNewSlot != nil { // ⌘V sobre un slot nuevo
                    if self.appState.isInlineEditing {
                        self.appState.endInlineEdit(save: true)
                        self.window?.makeFirstResponder(nil)
                    }
                    self.appState.saveClipboardToPendingSlot()
                    return nil
                }
            }
            if event.keyCode == 53 { // Esc — cerrar modal del panel antes que la ventana
                if self.appState.isNewLibraryFormPresented {
                    self.appState.isNewLibraryFormPresented = false
                    return nil
                }
                if self.appState.isSaveClipboardSlotPickerPresented {
                    self.appState.isSaveClipboardSlotPickerPresented = false
                    return nil
                }
                if self.appState.deleteLibraryConfirmation != nil {
                    self.appState.deleteLibraryConfirmation = nil
                    return nil
                }
                if self.appState.renameLibraryTarget != nil {
                    self.appState.renameLibraryTarget = nil
                    return nil
                }
                self.hide(animated: true, returningTo: self.appState.focusTracker.pasteDestination())
                return nil
            }
            return event
        }
    }

    /// Clic en el panel (fuera del campo) o en otra ventana: guarda y sale de edición.
    private func setupMouseMonitor() {
        mouseMonitor = NSEvent.addLocalMonitorForEvents(matching: .leftMouseDown) { [weak self] event in
            guard let self, self.appState.isInlineEditing else { return event }
            if event.window == self.window, Self.isClickInTextEditor(event, window: self.window) {
                return event
            }
            self.appState.endInlineEdit(save: true)
            self.window?.makeFirstResponder(nil)
            return nil
        }
    }

    private static func isClickInTextEditor(_ event: NSEvent, window: NSWindow?) -> Bool {
        guard let window else { return false }
        var view: NSView? = window.contentView?.hitTest(event.locationInWindow)
        while let current = view {
            if current is NSTextView || current is NSTextField { return true }
            view = current.superview
        }
        return false
    }
}

/// NSPanel que puede recibir teclas.
private final class FloatingPanel: NSPanel {
    override var canBecomeKey: Bool { true }
    override var canBecomeMain: Bool { true }
}
