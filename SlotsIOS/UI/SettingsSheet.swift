import CloudKit
import SwiftUI

/// Ajustes, con el mismo criterio que los del Mac: secciones con filas (título a la izquierda, control a la derecha).
/// Orden: Bibliotecas, Historial, Atajos, Permisos, Ayuda y Acerca de.
struct SettingsSheet: View {
    @Environment(\.dismiss) private var dismiss
    @AppStorage("confirmLibraryDelete") private var confirmLibraryDelete = true
    @AppStorage("hasCompletedOnboarding") private var hasCompletedOnboarding = true
    @AppStorage(ClipboardHistory.limitKey, store: ClipboardHistory.defaults) private var historyLimit = ClipboardHistory.defaultLimit
    @AppStorage(ClipboardHistory.skipSensitiveKey, store: ClipboardHistory.defaults) private var skipSensitive = false
    @State private var iCloudStatus = "Comprobando…"
    @State private var showClearHistory = false
    @State private var historyCount = ClipboardHistory.load().count
    @Environment(AccountService.self) private var account
    @Environment(LicenseService.self) private var license
    @Environment(SubscriptionService.self) private var subscription
    @AppStorage("slotsEnforceLicense") private var enforceLicense = false
    @State private var nameDraft = ""
    @AppStorage(AppearanceMode.storageKey) private var appearance = AppearanceMode.system.rawValue
    @State private var accountError: String?
    @State private var showSignOut = false
    @State private var showDeleteAccount = false
    @State private var showDeletePassword = false
    @State private var deletePassword = ""
    @State private var isWorking = false

    private static let privacyURL = URL(string: "https://getslots.app/privacy.html")!
    private static let websiteURL = URL(string: "https://getslots.app")!

    private var version: String {
        let info = Bundle.main.infoDictionary
        let short = info?["CFBundleShortVersionString"] as? String ?? ""
        let build = info?["CFBundleVersion"] as? String ?? ""
        return "\(short) (\(build))"
    }

    /// Pestañas de Ajustes, las mismas que en el Mac (la de Cuenta se suma cuando exista el inicio de sesión).
    enum Tab: String, CaseIterable, Identifiable {
        case general = "General", account = "Cuenta", shortcuts = "Atajos", permissions = "Permisos"
        var id: String { rawValue }
    }

    @State private var tab: Tab = .general

    var body: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            SheetHeader(title: "Ajustes") { dismiss() }
            tabBar
            ScrollView {
                VStack(alignment: .leading, spacing: SlotsSpace.l) {
                    Text(tab.rawValue)
                        .slotsText(28, tracking: -0.03, lineHeight: 1.05)
                        .foregroundStyle(SlotsColor.textoPrincipal)
                        .accessibilityAddTraits(.isHeader)
                    content(for: tab)
                }
                .padding(.bottom, SlotsSpace.xl)
                // Misma transición que al cambiar de pestaña en el Mac.
                .id("tab-\(tab.rawValue)")
                .transition(.opacity.combined(with: .offset(x: 16)))
            }
            .scrollIndicators(.hidden)
            .animation(.easeOut(duration: 0.22), value: tab)
            .clipped()
        }
        .padding(.horizontal, SlotsSpace.m)
        .padding(.top, 28)
        .slotsSheetStyle()
        .task { await loadICloudStatus() }
        .onChange(of: historyLimit) { _, _ in ClipboardHistory.enforceLimit() }
        .onAppear { nameDraft = account.profile?.displayName ?? "" }
        .sheet(isPresented: $showSignOut) {
            ConfirmDeleteSheet(
                title: "¿Cerrar sesión?",
                message: "Tus slots y tu historial se quedan en este iPhone. Para volver a usar Slots vas a tener que iniciar sesión.",
                confirmTitle: "Cerrar sesión"
            ) {
                account.signOut()
                dismiss()
            }
        }
        .sheet(isPresented: $showDeleteAccount) {
            ConfirmDeleteSheet(
                title: "¿Eliminar tu cuenta?",
                message: "Se borra tu cuenta de Slots. No se puede deshacer. Tus slots en este iPhone no se tocan.",
                confirmTitle: "Eliminar cuenta"
            ) {
                if account.profile?.provider == .email { showDeletePassword = true } else { deleteAccount(password: nil) }
            }
        }
        .alert("Confirmá tu contraseña", isPresented: $showDeletePassword) {
            SecureField("Contraseña", text: $deletePassword)
            Button("Eliminar cuenta", role: .destructive) {
                deleteAccount(password: deletePassword)
                deletePassword = ""
            }
            Button("Cancelar", role: .cancel) { deletePassword = "" }
        } message: {
            Text("Por seguridad, escribí tu contraseña para eliminar tu cuenta.")
        }
        .sheet(isPresented: $showClearHistory) {
            ConfirmDeleteSheet(
                title: "¿Vaciar el historial?",
                message: "Se borran todos los ítems guardados en este iPhone. No afecta a tus slots ni al historial del Mac.",
                confirmTitle: "Vaciar historial"
            ) {
                ClipboardHistory.clear()
                historyCount = 0
            }
        }
    }

    private var tabBar: some View {
        HStack(spacing: SlotsSpace.s) {
            ForEach(Tab.allCases) { item in
                let isSelected = item == tab
                Button { withAnimation(.easeOut(duration: 0.22)) { tab = item } } label: {
                    Text(item.rawValue).slotsText(15)
                    .lineLimit(1)
                    .minimumScaleFactor(0.85)
                    .foregroundStyle(isSelected ? SlotsColor.pillActivaTexto : SlotsColor.textoPrincipal)
                    .padding(.horizontal, 12)
                    .frame(height: 44)
                    .background(isSelected ? SlotsColor.pillActivaFondo : SlotsColor.pillInactiva, in: Capsule())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(isSelected ? .isSelected : [])
            }
            Spacer(minLength: 0)
        }
    }

    @ViewBuilder private func content(for tab: Tab) -> some View {
        switch tab {
        case .account:
            accountContent
        case .general:
            block("Apariencia") {
                card {
                    VStack(alignment: .leading, spacing: 12) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Tema").slotsText(15).foregroundStyle(SlotsColor.textoPrincipal)
                            Text("Automático sigue al modo de tu iPhone.")
                                .slotsText(13, medium: false, lineHeight: 1.3)
                                .foregroundStyle(SlotsColor.textoSecundario)
                        }
                        HStack(spacing: 8) {
                            ForEach(AppearanceMode.allCases) { mode in
                                let isSelected = mode.rawValue == appearance
                                Button {
                                    appearance = mode.rawValue
                                    AppearanceMode.apply(mode, animated: true)
                                } label: {
                                    Text(mode.title)
                                        .slotsText(14)
                                        .lineLimit(1)
                                        .foregroundStyle(isSelected ? SlotsColor.pillActivaTexto : SlotsColor.textoPrincipal)
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 36)
                                        .background(isSelected ? SlotsColor.pillActivaFondo : SlotsColor.botonSecundario, in: Capsule())
                                }
                                .buttonStyle(.plain)
                                .accessibilityAddTraits(isSelected ? .isSelected : [])
                            }
                        }
                    }
                    .padding(.horizontal, SlotsSpace.m)
                    .padding(.vertical, 14)
                }
            }
            block("Bibliotecas") {
                card {
                    row("Confirmar antes de eliminar una biblioteca") {
                        Toggle("", isOn: $confirmLibraryDelete).labelsHidden().tint(SlotsColor.naranja)
                    }
                }
            }
            block("Historial") {
                card {
                    row("Límite: \(historyLimit) ítems") {
                        Stepper("", value: $historyLimit, in: 10...200, step: 10).labelsHidden()
                    }
                    divider
                    row("Ignorar contenido sensible", detail: "No guarda lo que un administrador de contraseñas marca como oculto.") {
                        Toggle("", isOn: $skipSensitive).labelsHidden().tint(SlotsColor.naranja)
                    }
                    divider
                    row("Vaciar historial", destructive: true) {
                        pill("Vaciar", destructive: true) { showClearHistory = true }
                            .disabled(historyCount == 0)
                            .opacity(historyCount == 0 ? 0.4 : 1)
                    }
                }
            }
            block("Ayuda") {
                card {
                    row("Ver la bienvenida otra vez") {
                        pill("Ver") {
                            hasCompletedOnboarding = false
                            dismiss()
                        }
                    }
                    divider
                    row("Política de privacidad") { pill("Abrir") { UIApplication.shared.open(Self.privacyURL) } }
                    divider
                    row("Sitio web") { pill("Abrir") { UIApplication.shared.open(Self.websiteURL) } }
                }
            }
            block("Acerca de") {
                card {
                    row("Versión") { Text(version).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario) }
                    divider
                    row("iCloud", detail: "Tus slots se sincronizan por iCloud con tus otros dispositivos.") {
                        Text(iCloudStatus).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                    }
                }
            }
        case .shortcuts:
            block("Guardar en el historial", caption: "iPhone no permite gestos propios, pero podés usar los de iOS.") {
                card {
                    row("Guardar en Slots", detail: "Guarda lo que copiaste en el historial, sin abrir la app. Con Siri: «Oye Siri, guardar en Slots».") {
                        pill("Agregar") { UIApplication.shared.open(HistoryShortcut.url) }
                    }
                }
                guide(
                    icon: "hand.tap",
                    title: "Tocar atrás o Botón de Acción",
                    steps: [
                        "Agregá el atajo «Guardar en Slots» con el botón de arriba.",
                        "Tocar atrás: Ajustes › Accesibilidad › Tocar › Tocar atrás, elegí «Doble toque» o «Triple toque» y, en la lista de Atajos, «Guardar en Slots».",
                        "Botón de Acción: Ajustes › Botón de acción › Atajo, y elegí «Guardar en Slots».",
                    ]
                )
                guide(
                    icon: "switch.2",
                    title: "Centro de Control",
                    steps: [
                        "Agregá el atajo «Guardar en Slots» con el botón de arriba.",
                        "Mantené presionado un lugar libre del Centro de Control y tocá «Agregar un control».",
                        "Elegí el control «Atajos» de iOS y, en él, «Guardar en Slots».",
                    ]
                )
            }
            block("Widgets") {
                guide(
                    icon: "square.grid.2x2",
                    title: "Slots en la pantalla de inicio",
                    steps: [
                        "Mantené presionada la pantalla de inicio › «+» › Slots.",
                        "Tocá un slot para copiarlo sin abrir la app. Las flechas pasan de página.",
                    ]
                )
            }
        case .permissions:
            block("Pegar", caption: "Cuando pegás algo copiado en otra app, iOS pregunta si lo permitís. Elegí «Permitir» una vez y no vuelve a preguntar.") {
                card {
                    row("Pegar desde otras apps", detail: "En Ajustes de Slots, elegí «Permitir». Si no ves la opción, usá antes un botón para pegar en Slots.") {
                        pill("Abrir Ajustes") {
                            if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
                        }
                    }
                }
            }
        }
    }

    // MARK: - Cuenta

    @ViewBuilder private var accountContent: some View {
        if let profile = account.profile {
            block("Tu cuenta") {
                card {
                    HStack(spacing: 14) {
                        Text(profile.initial)
                            .slotsText(18)
                            .foregroundStyle(.white)
                            .frame(width: 48, height: 48)
                            .background(SlotsColor.naranja, in: Circle())
                        VStack(alignment: .leading, spacing: 2) {
                            Text(profile.displayName ?? profile.email ?? "Cuenta de Slots")
                                .slotsText(16).foregroundStyle(SlotsColor.textoPrincipal).lineLimit(1)
                            Text("Conectada con \(profile.provider.title)")
                                .slotsText(13, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(SlotsSpace.m)
                    if let email = profile.email {
                        divider
                        row("Email") {
                            Text(email).slotsText(14, medium: false).foregroundStyle(SlotsColor.textoSecundario).lineLimit(1)
                        }
                    }
                    divider
                    row("Nombre y apellido") {
                        HStack(spacing: 8) {
                            TextField("Tu nombre", text: $nameDraft)
                                .slotsText(15, medium: false)
                                .multilineTextAlignment(.trailing)
                                .submitLabel(.done)
                                .onSubmit(saveName)
                            if nameDraft.trimmingCharacters(in: .whitespacesAndNewlines) != (profile.displayName ?? "") {
                                pill("Guardar", action: saveName)
                            }
                        }
                    }
                }
            }
            if let accountError {
                Text(accountError).slotsText(14, medium: false).foregroundStyle(SlotsColor.rosadoTexto)
            }
            block("Licencia") {
                card {
                    row(licenseTitle, detail: licenseDetail) { EmptyView() }
                    divider
                    if subscription.hasEntitlement {
                        row("Suscripción del App Store", detail: subscription.expiresAt.map { "Se renueva el \($0.formatted(date: .long, time: .omitted))." }) {
                            pill("Gestionar") { subscription.manage() }
                        }
                    } else if license.status != .active && license.status != .free {
                        row("Suscripción anual", detail: "\(subscription.priceText) por año. Se renueva sola hasta que la canceles. Vale en iPhone y Mac.") {
                            pill(subscription.isPurchasing ? "…" : "Suscribirme") {
                                guard let uid = account.profile?.uid else { return }
                                Task { await subscription.purchase(uid: uid); accountError = subscription.errorMessage }
                            }
                        }
                    }
                    divider
                    row("Restaurar compras") {
                        pill(subscription.isRestoring ? "…" : "Restaurar") {
                            Task { await subscription.restore(); accountError = subscription.errorMessage }
                        }
                    }
                    #if DEBUG
                    if !ProcessInfo.processInfo.arguments.contains("-slotsFakeAccount") {
                    divider
                    row("Probar bloqueo (solo desarrollo)") {
                        Toggle("", isOn: $enforceLicense).labelsHidden().tint(SlotsColor.naranja)
                            .onChange(of: enforceLicense) { _, _ in license.refreshIfNeeded(force: true) }
                    }
                    }
                    #endif
                }
            }
            if let devices = license.snapshot?.devices, !devices.isEmpty {
                block("Dispositivos", caption: "Podés usar Slots en hasta 3 dispositivos.") {
                    card {
                        ForEach(Array(devices.enumerated()), id: \.element.id) { index, device in
                            if index > 0 { divider }
                            row(device.name, detail: device.current ? "Este iPhone" : nil) {
                                if !device.current {
                                    pill("Quitar", destructive: true) { Task { await license.check(removing: device.id) } }
                                }
                            }
                        }
                    }
                }
            }
            block("Sesión") {
                card {
                    row("Cerrar sesión") { pill("Cerrar") { showSignOut = true } }
                    divider
                    row("Eliminar cuenta", detail: "Borra tu cuenta de Slots. Tus slots no se tocan.", destructive: true) {
                        pill("Eliminar", destructive: true) { showDeleteAccount = true }
                    }
                }
            }
            .disabled(isWorking)
        }
    }

    private var licenseTitle: String {
        switch license.status {
        case .trial?: "Prueba gratis"
        case .active?: "Suscripción activa"
        case .grace?: "Pago pendiente"
        case .free?: "Acceso gratis"
        case .expired?: "Prueba terminada"
        case .deviceLimit?: "Límite de dispositivos"
        case .needsVerification?: "Falta confirmar el email"
        case nil: "Comprobando…"
        }
    }

    private var licenseDetail: String? {
        guard let until = license.snapshot?.until else { return nil }
        let date = Date(timeIntervalSince1970: until / (until > 1e11 ? 1000 : 1)).formatted(date: .long, time: .omitted)
        switch license.status {
        case .trial?: return "Termina el \(date)."
        case .active?: return "Se renueva el \(date)."
        case .grace?: return "Actualizá el pago antes del \(date)."
        default: return nil
        }
    }

    private func saveName() {
        let name = nameDraft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else { return }
        accountError = nil
        Task {
            do { try await account.updateDisplayName(name) }
            catch let failure as AccountService.Failure { accountError = failure.message.isEmpty ? nil : failure.message }
            catch { accountError = "No se pudo completar. Probá de nuevo." }
        }
    }

    private func deleteAccount(password: String?) {
        isWorking = true
        accountError = nil
        Task {
            defer { isWorking = false }
            do { try await account.deleteAccount(password: password) }
            catch let failure as AccountService.Failure { accountError = failure.message.isEmpty ? nil : failure.message }
            catch { accountError = "No se pudo completar. Probá de nuevo." }
        }
    }

    private func block<Content: View>(_ title: String, caption: String? = nil, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: SlotsSpace.s) {
            Text(title)
                .slotsText(13)
                .foregroundStyle(SlotsColor.textoSecundario)
                .textCase(.uppercase)
            if let caption {
                Text(caption)
                    .slotsText(14, medium: false, lineHeight: 1.35)
                    .foregroundStyle(SlotsColor.textoTerciario)
            }
            content()
        }
    }

    private func card<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(spacing: 0) { content() }
            .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
    }

    // MARK: - Piezas (mismo patrón que SettingsSection y SettingsRow del Mac)

    private var divider: some View {
        Divider().overlay(SlotsColor.linea).padding(.horizontal, SlotsSpace.m)
    }

    private func row<Control: View>(_ title: String, detail: String? = nil, destructive: Bool = false, @ViewBuilder control: () -> Control) -> some View {
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).slotsText(15).foregroundStyle(destructive ? SlotsColor.rosadoTexto : SlotsColor.textoPrincipal)
                if let detail {
                    Text(detail).slotsText(13, medium: false, lineHeight: 1.3).foregroundStyle(SlotsColor.textoSecundario)
                }
            }
            Spacer(minLength: 8)
            control()
        }
        .padding(.horizontal, SlotsSpace.m)
        .padding(.vertical, 14)
        .frame(minHeight: 56)
    }

    private func pill(_ title: String, destructive: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .slotsText(14)
                .foregroundStyle(destructive ? SlotsColor.rosadoTexto : SlotsColor.textoPrincipal)
                .padding(.horizontal, 14)
                .frame(height: 34)
                .background(destructive ? SlotsColor.rosado : SlotsColor.botonSecundario, in: Capsule())
        }
        .buttonStyle(.plain)
    }

    private func loadICloudStatus() async {
        let status = try? await CKContainer(identifier: "iCloud.com.hotslot.app").accountStatus()
        switch status {
        case .available: iCloudStatus = "Activo"
        case .noAccount: iCloudStatus = "Sin cuenta de iCloud"
        case .restricted: iCloudStatus = "Restringido"
        case .temporarilyUnavailable: iCloudStatus = "No disponible por ahora"
        default: iCloudStatus = "No se pudo comprobar"
        }
    }

    private func guide(icon: String, title: String, steps: [String]) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                Image(systemName: icon)
                    .font(.system(size: 16, weight: .medium))
                    .foregroundStyle(SlotsColor.accionTexto)
                    .frame(width: 36, height: 36)
                    .background(SlotsColor.accionFondo, in: Circle())
                Text(title).slotsText(17).foregroundStyle(SlotsColor.textoPrincipal)
            }
            ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                HStack(alignment: .top, spacing: 10) {
                    Text("\(index + 1)")
                        .slotsText(12)
                        .foregroundStyle(SlotsColor.textoPrincipal)
                        .frame(width: 22, height: 22)
                        .background(SlotsColor.botonSecundario, in: Circle())
                    Text(step)
                        .slotsText(15, medium: false, lineHeight: 1.35)
                        .foregroundStyle(SlotsColor.textoTerciario)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
        .padding(SlotsSpace.m)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
    }
}
