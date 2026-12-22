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
        case general = "General", account = "Cuenta", shortcuts = "Widgets", permissions = "Permisos"
        var id: String { rawValue }
    }

    @State private var tab: Tab = .general

    var body: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            SheetHeader(title: tr("Ajustes")) { dismiss() }
            tabBar
            ScrollView {
                VStack(alignment: .leading, spacing: SlotsSpace.l) {
                    Text(tr(tab.rawValue))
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
                title: tr("¿Cerrar sesión?"),
                message: tr("Tus slots y tu historial se quedan en este iPhone. Para volver a usar Slots vas a tener que iniciar sesión."),
                confirmTitle: tr("Cerrar sesión")
            ) {
                account.signOut()
                dismiss()
            }
        }
        .sheet(isPresented: $showDeleteAccount) {
            ConfirmDeleteSheet(
                title: tr("¿Eliminar tu cuenta?"),
                message: tr("Se borra tu cuenta de Slots. No se puede deshacer. Tus slots en este iPhone no se tocan."),
                confirmTitle: tr("Eliminar cuenta")
            ) {
                if account.profile?.provider == .email { showDeletePassword = true } else { deleteAccount(password: nil) }
            }
        }
        .alert(tr("Confirmá tu contraseña"), isPresented: $showDeletePassword) {
            SecureField(tr("Contraseña"), text: $deletePassword)
            Button(tr("Eliminar cuenta"), role: .destructive) {
                deleteAccount(password: deletePassword)
                deletePassword = ""
            }
            Button(tr("Cancelar"), role: .cancel) { deletePassword = "" }
        } message: {
            Text(tr("Por seguridad, escribí tu contraseña para eliminar tu cuenta."))
        }
        .sheet(isPresented: $showClearHistory) {
            ConfirmDeleteSheet(
                title: tr("¿Vaciar el historial?"),
                message: tr("Se borran todos los ítems guardados en este iPhone. No afecta a tus slots ni al historial del Mac."),
                confirmTitle: tr("Vaciar historial")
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
                    Text(tr(item.rawValue)).slotsText(15)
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
            block(tr("Apariencia")) {
                card {
                    VStack(alignment: .leading, spacing: 12) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(tr("Tema")).slotsText(15).foregroundStyle(SlotsColor.textoPrincipal)
                            Text(tr("Automático sigue al modo de tu iPhone."))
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
                                    Text(tr(mode.title))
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
            block(tr("Idioma")) {
                card {
                    VStack(alignment: .leading, spacing: 12) {
                        Text(tr("Automático usa el idioma de tu iPhone."))
                            .slotsText(13, medium: false, lineHeight: 1.3)
                            .foregroundStyle(SlotsColor.textoSecundario)
                        HStack(spacing: 8) {
                            languageOption(nil)
                            ForEach(AppLanguage.allCases) { languageOption($0) }
                        }
                    }
                    .padding(.horizontal, SlotsSpace.m)
                    .padding(.vertical, 14)
                }
            }
            block(tr("Bibliotecas")) {
                card {
                    row(tr("Confirmar antes de eliminar una biblioteca")) {
                        Toggle("", isOn: $confirmLibraryDelete).labelsHidden().tint(SlotsColor.naranja)
                    }
                }
            }
            if Features.history { block(tr("Historial")) {
                card {
                    row(trf("Límite: %lld ítems", historyLimit)) {
                        Stepper("", value: $historyLimit, in: 10...200, step: 10).labelsHidden()
                    }
                    divider
                    row(tr("Ignorar contenido sensible"), detail: tr("No guarda lo que un administrador de contraseñas marca como oculto.")) {
                        Toggle("", isOn: $skipSensitive).labelsHidden().tint(SlotsColor.naranja)
                    }
                    divider
                    row(tr("Vaciar historial"), destructive: true) {
                        pill(tr("Vaciar"), destructive: true) { showClearHistory = true }
                            .disabled(historyCount == 0)
                            .opacity(historyCount == 0 ? 0.4 : 1)
                    }
                }
            } }
            block(tr("Ayuda")) {
                card {
                    row(tr("Ver la bienvenida otra vez")) {
                        pill(tr("Ver")) {
                            hasCompletedOnboarding = false
                            dismiss()
                        }
                    }
                    divider
                    row(tr("Política de privacidad")) { pill(tr("Abrir")) { UIApplication.shared.open(Self.privacyURL) } }
                    divider
                    row(tr("Sitio web")) { pill(tr("Abrir")) { UIApplication.shared.open(Self.websiteURL) } }
                }
            }
            block(tr("Acerca de")) {
                card {
                    row(tr("Versión")) { Text(version).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario) }
                    divider
                    row("iCloud", detail: tr("Tus slots se sincronizan por iCloud con tus otros dispositivos.")) {
                        Text(tr(iCloudStatus)).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                    }
                }
            }
        case .shortcuts:
            if Features.history { block(tr("Guardar en el historial"), caption: tr("iPhone no permite gestos propios, pero podés usar los de iOS.")) {
                card {
                    row(tr("Guardar en Slots"), detail: tr("Guarda lo que copiaste en el historial, sin abrir la app. Con Siri: «Oye Siri, guardar en Slots».")) {
                        pill(tr("Agregar")) { UIApplication.shared.open(HistoryShortcut.url) }
                    }
                }
                guide(
                    icon: "hand.tap",
                    title: tr("Tocar atrás o Botón de Acción"),
                    steps: [
                        tr("Agregá el atajo «Guardar en Slots» con el botón de arriba."),
                        tr("Tocar atrás: Ajustes › Accesibilidad › Tocar › Tocar atrás, elegí «Doble toque» o «Triple toque» y, en la lista de Atajos, «Guardar en Slots»."),
                        tr("Botón de Acción: Ajustes › Botón de acción › Atajo, y elegí «Guardar en Slots»."),
                    ]
                )
                guide(
                    icon: "switch.2",
                    title: tr("Centro de Control"),
                    steps: [
                        tr("Agregá el atajo «Guardar en Slots» con el botón de arriba."),
                        tr("Mantené presionado un lugar libre del Centro de Control y tocá «Agregar un control»."),
                        tr("Elegí el control «Atajos» de iOS y, en él, «Guardar en Slots»."),
                    ]
                )
            } }
            block("Widgets") {
                guide(
                    icon: "square.grid.2x2",
                    title: tr("Slots en la pantalla de inicio"),
                    steps: [
                        tr("Mantené presionada la pantalla de inicio › «+» › Slots."),
                        tr("Tocá un slot para copiarlo sin abrir la app. Las flechas pasan de página."),
                    ]
                )
            }
        case .permissions:
            block(tr("Pegar"), caption: tr("Cuando pegás algo copiado en otra app, iOS pregunta si lo permitís. Elegí «Permitir» una vez y no vuelve a preguntar.")) {
                card {
                    row(tr("Pegar desde otras apps"), detail: tr("En Ajustes de Slots, elegí «Permitir». Si no ves la opción, usá antes un botón para pegar en Slots.")) {
                        pill(tr("Abrir Ajustes")) {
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
            block(tr("Tu cuenta")) {
                card {
                    HStack(spacing: 14) {
                        Text(profile.initial)
                            .slotsText(18)
                            .foregroundStyle(.white)
                            .frame(width: 48, height: 48)
                            .background(SlotsColor.naranja, in: Circle())
                        VStack(alignment: .leading, spacing: 2) {
                            Text(profile.displayName ?? profile.email ?? tr("Cuenta de Slots"))
                                .slotsText(16).foregroundStyle(SlotsColor.textoPrincipal).lineLimit(1)
                            Text(trf("Conectada con %@", profile.provider.title))
                                .slotsText(13, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(SlotsSpace.m)
                    if let email = profile.email {
                        divider
                        row(tr("Email")) {
                            Text(email).slotsText(14, medium: false).foregroundStyle(SlotsColor.textoSecundario).lineLimit(1)
                        }
                    }
                    divider
                    row(tr("Nombre y apellido")) {
                        HStack(spacing: 8) {
                            TextField(tr("Tu nombre"), text: $nameDraft)
                                .slotsText(15, medium: false)
                                .multilineTextAlignment(.trailing)
                                .submitLabel(.done)
                                .onSubmit(saveName)
                            if nameDraft.trimmingCharacters(in: .whitespacesAndNewlines) != (profile.displayName ?? "") {
                                pill(tr("Guardar"), action: saveName)
                            }
                        }
                    }
                }
            }
            if let accountError {
                Text(accountError).slotsText(14, medium: false).foregroundStyle(SlotsColor.rosadoTexto)
            }
            block(tr("Licencia")) {
                card {
                    row(licenseTitle, detail: licenseDetail) { EmptyView() }
                    divider
                    if subscription.hasEntitlement {
                        row(tr("Suscripción del App Store"), detail: subscription.expiresAt.map { trf("Se renueva el %@.", $0.formatted(.dateTime.day().month(.wide).year().locale(LanguageStore.shared.language.locale))) }) {
                            pill(tr("Gestionar")) { subscription.manage() }
                        }
                    } else if license.status != .active && license.status != .free {
                        row(tr("Suscripción anual"), detail: trf("%@ por año. Se renueva sola hasta que la canceles. Vale en iPhone y Mac.", subscription.priceText)) {
                            pill(subscription.isPurchasing ? "…" : tr("Suscribirme")) {
                                guard let uid = account.profile?.uid else { return }
                                Task { await subscription.purchase(uid: uid); accountError = subscription.errorMessage }
                            }
                        }
                    }
                    divider
                    row(tr("Restaurar compras")) {
                        pill(subscription.isRestoring ? "…" : tr("Restaurar")) {
                            Task { await subscription.restore(); accountError = subscription.errorMessage }
                        }
                    }
                    #if DEBUG
                    if !ProcessInfo.processInfo.arguments.contains("-slotsFakeAccount") {
                    divider
                    row(tr("Probar bloqueo (solo desarrollo)")) {
                        Toggle("", isOn: $enforceLicense).labelsHidden().tint(SlotsColor.naranja)
                            .onChange(of: enforceLicense) { _, _ in license.refreshIfNeeded(force: true) }
                    }
                    }
                    #endif
                }
            }
            if let devices = license.snapshot?.devices, !devices.isEmpty {
                block(tr("Dispositivos"), caption: tr("Podés usar Slots en hasta 3 dispositivos.")) {
                    card {
                        ForEach(Array(devices.enumerated()), id: \.element.id) { index, device in
                            if index > 0 { divider }
                            row(device.name, detail: device.current ? tr("Este iPhone") : nil) {
                                if !device.current {
                                    pill(tr("Quitar"), destructive: true) { Task { await license.check(removing: device.id) } }
                                }
                            }
                        }
                    }
                }
            }
            block(tr("Sesión")) {
                card {
                    row(tr("Cerrar sesión")) { pill(tr("Cerrar")) { showSignOut = true } }
                    divider
                    row(tr("Eliminar cuenta"), detail: tr("Borra tu cuenta de Slots. Tus slots no se tocan."), destructive: true) {
                        pill(tr("Eliminar"), destructive: true) { showDeleteAccount = true }
                    }
                }
            }
            .disabled(isWorking)
        }
    }

    private var licenseTitle: String {
        switch license.status {
        case .trial?: tr("Prueba gratis")
        case .active?: tr("Suscripción activa")
        case .grace?: tr("Pago pendiente")
        case .free?: tr("Acceso gratis")
        case .expired?: tr("Prueba terminada")
        case .deviceLimit?: tr("Límite de dispositivos")
        case .needsVerification?: tr("Falta confirmar el email")
        case nil: tr("Comprobando…")
        }
    }

    private var licenseDetail: String? {
        guard let until = license.snapshot?.until else { return nil }
        let date = Date(timeIntervalSince1970: until / (until > 1e11 ? 1000 : 1)).formatted(.dateTime.day().month(.wide).year().locale(LanguageStore.shared.language.locale))
        switch license.status {
        case .trial?: return trf("Termina el %@.", date)
        case .active?: return trf("Se renueva el %@.", date)
        case .grace?: return trf("Actualizá el pago antes del %@.", date)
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
            catch { accountError = tr("No se pudo completar. Probá de nuevo.") }
        }
    }

    private func deleteAccount(password: String?) {
        isWorking = true
        accountError = nil
        Task {
            defer { isWorking = false }
            do { try await account.deleteAccount(password: password) }
            catch let failure as AccountService.Failure { accountError = failure.message.isEmpty ? nil : failure.message }
            catch { accountError = tr("No se pudo completar. Probá de nuevo.") }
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

    /// Opción del selector de idioma: `nil` es Automático (el del iPhone).
    private func languageOption(_ language: AppLanguage?) -> some View {
        let isSelected = LanguageStore.shared.preference == language
        return Button {
            LanguageStore.shared.choose(language)
        } label: {
            Text(language?.title ?? tr("Automático"))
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
