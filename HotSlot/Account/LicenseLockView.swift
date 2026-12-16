import AppKit
import SwiftUI

/// Tarjeta de bloqueo: prueba terminada, límite de dispositivos, email sin confirmar o sin verificación.
struct LicenseLockView: View {
    let appState: AppState
    @State private var busy = false
    @State private var message: String?

    private var license: LicenseService { appState.license }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            SlotsLogoMark(height: 40)
            content
            if let message {
                Text(message)
                    .font(SettingsStyle.regular(13))
                    .foregroundStyle(SlotsColor.textoSecundario)
                    .fixedSize(horizontal: false, vertical: true)
            }
            HStack {
                Button(tr("Cerrar sesión")) { appState.account.signOut() }
                Spacer()
                Button(tr("Salir de Slots")) { NSApp.terminate(nil) }
            }
            .buttonStyle(.plain)
            .font(SettingsStyle.medium(13))
            .foregroundStyle(SlotsColor.textoSecundario)
            .padding(.top, 8)
        }
        .padding(EdgeInsets(top: 32, leading: 28, bottom: 24, trailing: 28))
        .frame(width: 440)
        .background(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .fill(SlotsColor.tarjeta)
                .shadow(color: Color(slotsHex: 0x28190A, opacity: 0.30), radius: 40, y: 30)
        )
        .disabled(busy)
    }

    @ViewBuilder
    private var content: some View {
        switch license.status {
        case .expired?:
            title(tr("Tu prueba terminó"))
            bodyText(tr("Suscribite por USD 9,99 al año para seguir usando Slots en tu Mac y en tu iPhone. Tus slots siguen acá, no se borra nada."))
            primary(tr("Suscribirme")) { appState.openPurchasePage() }
            secondary(tr("Ya pagué, actualizar")) { await refresh() }
        case .deviceLimit?:
            title(tr("Ya usás 3 dispositivos"))
            bodyText(tr("Quitá uno para usar Slots en esta Mac."))
            ForEach(license.snapshot?.devices ?? []) { device in
                HStack {
                    Text(device.name)
                        .font(SettingsStyle.medium(15))
                        .foregroundStyle(SlotsColor.textoPrincipal)
                    Spacer()
                    Button(tr("Quitar")) {
                        Task { busy = true; await license.check(removing: device.id); busy = false; appState.presentGate?() }
                    }
                    .buttonStyle(.plain)
                    .font(SettingsStyle.medium(13))
                    .foregroundStyle(SlotsColor.oxido)
                }
                .padding(.vertical, 6)
            }
        case .needsVerification?:
            title(tr("Confirmá tu email"))
            bodyText(tr("Te mandamos un mail con un enlace. Abrilo y después volvé acá."))
            primary(tr("Ya lo confirmé")) {
                await appState.account.reloadUser()
                await refresh()
            }
            secondary(tr("Reenviar email")) {
                do { try await appState.account.resendVerification(); message = tr("Listo, te lo mandamos de nuevo.") }
                catch { message = tr("No se pudo enviar. Probá en un rato.") }
            }
        default:
            title(tr("No pudimos verificar tu cuenta"))
            bodyText(license.offlineExpired
                ? tr("Hace mucho que no nos conectamos. Conectate a internet para seguir.")
                : tr("Revisá tu conexión y probá de nuevo."))
            primary(tr("Reintentar")) { await refresh() }
        }
    }

    private func refresh() async {
        busy = true
        message = nil
        await license.check()
        busy = false
        if license.hasAccess { appState.presentGate?() }
        else if license.status == .expired { message = tr("Todavía no vemos el pago. Puede tardar un minuto.") }
        else if let error = license.lastError { message = error }
    }

    private func title(_ text: String) -> some View {
        Text(text).font(SettingsStyle.medium(30)).tracking(-1.05)
            .foregroundStyle(SlotsColor.textoPrincipal).fixedSize(horizontal: false, vertical: true)
    }

    private func bodyText(_ text: String) -> some View {
        Text(text).font(SettingsStyle.regular(15)).foregroundStyle(SlotsColor.textoTerciario)
            .lineSpacing(3).fixedSize(horizontal: false, vertical: true)
    }

    private func primary(_ title: String, action: @escaping () async -> Void) -> some View {
        Button { Task { await action() } } label: {
            Text(title).font(SettingsStyle.medium(16)).foregroundStyle(SlotsColor.accionTexto)
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(Capsule(style: .continuous).fill(SlotsColor.accionFondo))
                .contentShape(Capsule())
        }
        .buttonStyle(TutorialPressStyle(scale: 0.95))
    }

    private func secondary(_ title: String, action: @escaping () async -> Void) -> some View {
        Button { Task { await action() } } label: {
            Text(title).font(SettingsStyle.medium(16)).foregroundStyle(SlotsColor.textoPrincipal)
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(Capsule(style: .continuous).fill(SlotsColor.teclaFondo))
                .contentShape(Capsule())
        }
        .buttonStyle(TutorialPressStyle(scale: 0.95))
    }
}

/// Ventana a pantalla completa con el velo y la tarjeta de bloqueo. No se cierra sola: se va cuando vuelve el acceso.
final class LicenseLockController: NSObject {
    private final class LockWindow: NSWindow {
        override var canBecomeKey: Bool { true }
    }

    private var window: NSWindow?
    var isVisible: Bool { window?.isVisible == true }

    @MainActor
    func show(appState: AppState) {
        guard window == nil, let screen = WindowPlacement.screenForMouse() ?? NSScreen.main else { return }
        let lock = LockWindow(contentRect: screen.frame, styleMask: [.borderless], backing: .buffered, defer: false)
        lock.isReleasedWhenClosed = false
        lock.isOpaque = false
        lock.backgroundColor = .clear
        lock.hasShadow = false
        lock.level = NSWindow.Level(rawValue: NSWindow.Level.floating.rawValue + 4)
        lock.collectionBehavior = [.canJoinAllSpaces, .fullScreenAuxiliary]
        lock.animationBehavior = .none
        let root = ZStack {
            VisualEffectBackground(material: .hudWindow, blendingMode: .behindWindow, cornerRadius: 0).opacity(0.6)
            Color(slotsHex: 0x1C140E, opacity: 0.30)
            LicenseLockView(appState: appState)
        }
        .ignoresSafeArea()
        let hosting = NSHostingController(rootView: root)
        hosting.safeAreaRegions = []
        lock.contentViewController = hosting
        lock.setFrame(screen.frame, display: true)
        lock.alphaValue = 0
        window = lock
        NSApp.activate(ignoringOtherApps: true)
        lock.makeKeyAndOrderFront(nil)
        WindowPlacement.fadeIn(lock)
    }

    @MainActor
    func hide() {
        guard let window else { return }
        self.window = nil
        NSAnimationContext.runAnimationGroup({ context in
            context.duration = 0.18
            window.animator().alphaValue = 0
        }, completionHandler: {
            window.orderOut(nil)
            window.contentViewController = nil
        })
    }
}
