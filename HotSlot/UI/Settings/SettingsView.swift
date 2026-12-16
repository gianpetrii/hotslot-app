import AppKit
import Combine
import ServiceManagement
import SwiftUI

struct SettingsView: View {
    @Bindable var appState: AppState
    @State private var launchAtLogin = AppSettings.load().launchAtLogin
    @State private var playSound = AppSettings.load().playSoundOnPaste
    @State private var showNotchNotice = AppSettings.load().showNotchNotice
    @State private var historyLimit = AppSettings.load().historyLimit
    @State private var showNotchShelf = AppSettings.load().showNotchShelf
    @State private var notchHoverDelay = AppSettings.load().notchHoverDelay
    @State private var analyticsEnabled = AppSettings.load().analyticsEnabled
    @State private var confirmLibraryDelete = AppSettings.load().confirmLibraryDelete
    @State private var clickItemAction = AppSettings.load().clickItemAction
    @State private var accessibilityTrusted = AccessibilityPermission.isTrusted
    @State private var selectedTab: SettingsTab = .general

    @State private var accountBusy = false
    @State private var languagePreference: AppLanguage? = LanguageStore.shared.preference
    @State private var appearancePreference: AppAppearance? = AppAppearance.preference

    /// La pestaña Cuenta solo aparece si Firebase está configurado.
    private static var visibleTabs: [SettingsTab] { [.general, .hotkeys, .permissions, .account] }

    var body: some View {
        HStack(alignment: .top, spacing: 24) {
            sidebar
                .frame(width: 180)

            VStack(alignment: .leading, spacing: 0) {
                SettingsTabTitle(text: selectedTab.title)
                    .id("title-\(selectedTab.rawValue)")
                    .transition(.opacity.combined(with: .offset(x: 16)))

                Group {
                    switch selectedTab {
                    case .general:
                        generalTab
                    case .hotkeys:
                        HotkeysSettingsView()
                    case .permissions:
                        permissionsTab
                    case .account:
                        accountTab
                    }
                }
                .id("tab-\(selectedTab.rawValue)")
                .transition(.opacity.combined(with: .offset(x: 16)))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            .animation(.easeOut(duration: 0.22), value: selectedTab)
            .clipped()
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        }
        .padding(.horizontal, 32)
        .padding(.top, 32)
        .padding(.bottom, 32)
        .frame(width: WindowPlacement.settingsWindowSize.width, height: WindowPlacement.settingsWindowSize.height)
        .background {
            // Vidrio con valores fijos (sin material que cambie con lo que hay detrás): ver handoff de Ajustes.
            ZStack {
                VisualEffectBackground(material: .hudWindow, blendingMode: .behindWindow, cornerRadius: SlotsRadius.ventana)
                SlotsColor.vidrioTinte
            }
            .clipShape(RoundedRectangle(cornerRadius: SlotsRadius.ventana, style: .continuous))
        }
        .overlay(alignment: .top) {
            // Franja superior para arrastrar la ventana desde cualquier punto del borde de arriba.
            WindowDragHandle().frame(height: 26)
        }
        .overlay(alignment: .topTrailing) {
            SettingsCloseButton { appState.closeSettings?() }
                .padding(.top, 18)
                .padding(.trailing, 18)
        }
        .overlay {
            // Borde fino para que se note dónde termina la ventana.
            RoundedRectangle(cornerRadius: SlotsRadius.ventana, style: .continuous)
                .strokeBorder(SlotsColor.bordeVidrio, lineWidth: 1)
                .allowsHitTesting(false)
        }
        .onAppear {
            confirmLibraryDelete = AppSettings.load().confirmLibraryDelete
            clickItemAction = AppSettings.load().clickItemAction
            if let pending = appState.pendingSettingsTab {
                selectedTab = pending
                appState.pendingSettingsTab = nil
            }
        }
    }

    private var sidebar: some View {
        VStack(alignment: .leading, spacing: 6) {
            Spacer().frame(height: 6)
            ForEach(Self.visibleTabs, id: \.self) { tab in
                SettingsSidebarItem(
                    title: tab.title,
                    isSelected: selectedTab == tab,
                    badge: tab == .permissions ? (accessibilityTrusted ? .ok : .missing) : .none
                ) {
                    withAnimation(.easeOut(duration: 0.22)) { selectedTab = tab }
                }
            }

            Spacer(minLength: 0)

            Text("\(BrandDisplay.name) \(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0")")
                .font(SettingsStyle.regular(12))
                .foregroundStyle(SlotsColor.textoSecundario)
                .padding(.leading, SlotsSpace.xs)
        }
        .onReceive(Timer.publish(every: 1.5, on: .main, in: .common).autoconnect()) { _ in
            accessibilityTrusted = AccessibilityPermission.isTrusted
        }
    }

    private func saveSetting(_ change: (inout AppSettings) -> Void) {
        var settings = AppSettings.load()
        change(&settings)
        settings.save()
    }

    private func linkRow(_ title: String, detail: String? = nil, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            SettingsRow(title: title, detail: detail) {
                Image(systemName: "chevron.right")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(SettingsStyle.chevron)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private var generalTab: some View {
        ScrollViewReader { proxy in
            ScrollView {
                VStack(alignment: .leading, spacing: 27) {
                    SettingsSection(tr("Idioma")) {
                        SettingsCard {
                            SettingsRow(title: tr("Idioma")) {
                                SettingsOptions(
                                    options: [(nil, tr("Automático")), (AppLanguage.es, "Español"), (AppLanguage.en, "English")],
                                    selection: $languagePreference
                                )
                            }
                        }
                    }
                    .onChange(of: languagePreference) { _, value in
                        LanguageStore.shared.choose(value)
                    }

                    SettingsSection(tr("Apariencia")) {
                        SettingsCard {
                            SettingsRow(title: tr("Apariencia")) {
                                SettingsOptions(
                                    options: [(nil, tr("Automático")), (AppAppearance.light, tr("Claro")), (AppAppearance.dark, tr("Oscuro"))],
                                    selection: $appearancePreference
                                )
                            }
                        }
                    }
                    .onChange(of: appearancePreference) { _, value in
                        AppAppearance.choose(value)
                    }

                    SettingsSection(tr("Inicio")) {
                        SettingsCard {
                            SettingsRow(title: tr("Abrir al iniciar sesión")) {
                                SettingsSwitch(isOn: $launchAtLogin)
                            }
                            SettingsRow(
                                title: tr("Mostrar aviso en el notch"),
                                detail: tr("Aviso breve arriba al centro, bajo el notch o la barra de menú. Negro al confirmar, naranja si pide una acción.")
                            ) {
                                SettingsSwitch(isOn: $showNotchNotice)
                            }
                        }
                    }
                    .onChange(of: launchAtLogin) { _, newValue in updateLaunchAtLogin(newValue) }
                    .onChange(of: showNotchNotice) { _, newValue in
                        saveSetting { $0.showNotchNotice = newValue }
                    }

                    SettingsSection(tr("Barra del notch")) {
                        SettingsCard {
                            SettingsRow(
                                title: tr("Mostrar la barra al pasar el mouse por el notch"),
                                detail: tr("Muestra tus slots y bibliotecas al pasar por el notch (o el centro de la barra de menú). También se abre al arrastrar un archivo hacia ahí.")
                            ) {
                                SettingsSwitch(isOn: $showNotchShelf)
                            }
                            SettingsRow(
                                title: tr("Tiempo para abrir"),
                                detail: tr("Cuánto hay que dejar el mouse sobre el notch para que se abra la barra. Evita aperturas sin querer."),
                                disabled: !showNotchShelf
                            ) {
                                SettingsOptions(
                                    options: [(0.15, tr("Rápido")), (0.3, tr("Normal")), (0.6, tr("Lento"))],
                                    selection: $notchHoverDelay
                                )
                            }
                        }
                    }
                    .onChange(of: notchHoverDelay) { _, newValue in
                        saveSetting { $0.notchHoverDelay = newValue }
                        NotificationCenter.default.post(name: .notchShelfSettingChanged, object: nil)
                    }
                    .onChange(of: showNotchShelf) { _, newValue in
                        saveSetting { $0.showNotchShelf = newValue }
                        NotificationCenter.default.post(name: .notchShelfSettingChanged, object: nil)
                    }

                    SettingsSection(tr("Barra de menú")) {
                        SettingsCard {
                            linkRow(
                                trf("Cómo mantener %@ visible…", BrandDisplay.name),
                                detail: trf("macOS no permite fijar el ícono de %@ por código. Arrastralo con ⌘ hacia la derecha (junto al reloj) para que no lo reemplacen otros íconos.", BrandDisplay.name)
                            ) {
                                appState.suppressSettingsAutoClose()
                                MenuBarGuide.present()
                            }
                        }
                    }

                    SettingsSection(tr("Al hacer clic en un slot o el historial")) {
                        SettingsCard {
                            SettingsRow(title: tr("Acción"), detail: clickItemAction.caption) {
                                SettingsPicker(
                                    options: ClickItemAction.allCases.map { ($0, $0.title) },
                                    selection: $clickItemAction
                                )
                            }
                        }
                    }
                    .onChange(of: clickItemAction) { _, newValue in
                        saveSetting { $0.clickItemAction = newValue }
                    }

                    SettingsSection(tr("Bibliotecas")) {
                        SettingsCard {
                            SettingsRow(title: tr("Confirmar antes de eliminar una biblioteca")) {
                                SettingsSwitch(isOn: $confirmLibraryDelete)
                            }
                        }
                    }
                    .onChange(of: confirmLibraryDelete) { _, newValue in
                        appState.setConfirmLibraryDelete(newValue)
                    }

                    SettingsSection(tr("Historial")) {
                        SettingsCard {
                            SettingsRow(title: trf("Límite: %lld ítems", historyLimit)) {
                                SettingsStepper(value: $historyLimit, range: 10...500, step: 10)
                            }
                            SettingsRow(title: tr("Vaciar historial"), destructive: true) {
                                SettingsPillButton(title: tr("Vaciar")) {
                                    appState.confirm?(AppConfirmation(
                                        title: tr("¿Vaciar el historial?"),
                                        message: tr("Se borran los ítems del historial. Los slots no se tocan."),
                                        confirmTitle: tr("Vaciar historial"),
                                        destructive: true
                                    ) { appState.historyStore.clear() })
                                }
                            }
                        }
                    }
                    .onChange(of: historyLimit) { _, newValue in
                        saveSetting { $0.historyLimit = newValue }
                        appState.historyStore.historyLimit = newValue
                    }

                    SettingsSection(tr("Sonido")) {
                        SettingsCard {
                            SettingsRow(
                                title: tr("Sonidos de acciones"),
                                detail: tr("Pegar, guardar en un slot o cuando no se puede completar la acción.")
                            ) {
                                SettingsSwitch(isOn: $playSound)
                            }
                        }
                    }
                    .onChange(of: playSound) { _, newValue in
                        saveSetting { $0.playSoundOnPaste = newValue }
                    }

                    if Telemetry.isConfigured {
                        SettingsSection(tr("Privacidad")) {
                            SettingsCard {
                                SettingsRow(
                                    title: tr("Compartir uso anónimo"),
                                    detail: tr("Cuenta qué funciones se usan, sin enviar lo que copiás, nombres de archivos, bibliotecas o slots, ni quién sos. Apagado por defecto.")
                                ) {
                                    SettingsSwitch(isOn: $analyticsEnabled)
                                }
                                linkRow(tr("Política de privacidad")) {
                                    appState.suppressSettingsAutoClose(for: 30)
                                    NSWorkspace.shared.open(Self.privacyURL)
                                }
                            }
                        }
                        .onChange(of: analyticsEnabled) { _, newValue in
                            saveSetting {
                                $0.analyticsEnabled = newValue
                                $0.hasAnsweredAnalyticsPrompt = true
                            }
                            Telemetry.consentChanged()
                        }
                    }

                    SettingsSection(tr("Ayuda")) {
                        SettingsCard {
                            linkRow(trf("Cómo usar %@", BrandDisplay.name)) {
                                appState.openTutorial?()
                            }
                        }
                    }

                    SettingsSection(tr("Acerca de")) {
                        SettingsCard {
                            SettingsRow(title: tr("Versión")) {
                                SettingsValue(text: Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0")
                            }
                        }
                        Button {
                            appState.suppressSettingsAutoClose(for: 30)
                            NSWorkspace.shared.open(Self.iconAttributionURL)
                        } label: {
                            Text(tr("Reporte iconos creados por Magnific - Flaticon"))
                                .font(SettingsStyle.regular(13))
                                .foregroundStyle(SlotsColor.textoSecundario)
                                .padding(.horizontal, 4)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.bottom, 8)
            }
            .scrollIndicators(.hidden)
        }
    }

    // MARK: Cuenta

    private var accountTab: some View {
        let account = appState.account
        return ScrollView {
            VStack(alignment: .leading, spacing: 27) {
                SettingsSection {
                    SettingsCard {
                        if let profile = account.profile {
                            SettingsRow(title: tr("Foto"), detail: tr("Se guarda solo en esta Mac.")) {
                                HStack(spacing: 10) {
                                    ProfileAvatar(profile: profile, size: 36)
                                    if ProfilePhotoStore.shared.image != nil {
                                        SettingsPillButton(title: tr("Quitar")) { ProfilePhotoStore.shared.remove() }
                                    }
                                    SettingsPillButton(title: tr("Elegir foto")) { pickPhoto() }
                                }
                            }
                            SettingsRow(title: tr("Nombre y apellido"), detail: tr("Se guarda en tu cuenta de Slots.")) {
                                ProfileNameField(account: account, current: profile.displayName ?? "")
                            }
                            SettingsRow(title: profile.email ?? tr("Cuenta de Slots"), detail: trf("Conectada con %@", profile.provider.title)) {
                                SettingsPillButton(title: tr("Cerrar sesión")) {
                                    appState.confirm?(AppConfirmation(
                                        title: tr("¿Cerrar sesión?"),
                                        message: tr("Tus slots siguen en esta Mac."),
                                        confirmTitle: tr("Cerrar sesión")
                                    ) { appState.account.signOut() })
                                }
                            }
                        } else {
                            SettingsRow(
                                title: tr("Sin sesión iniciada"),
                                detail: tr("Iniciá sesión para tener tu cuenta de Slots. Más adelante vas a poder guardar tu licencia ahí y sincronizar con el iPhone.")
                            ) {
                                SettingsPillButton(title: tr("Iniciar sesión"), kind: .primary) {
                                    appState.openAccount?()
                                }
                                .disabled(!account.isConfigured)
                            }
                        }
                        SettingsRow(title: tr("Suscripción"), detail: subscriptionDetail) {
                            if LicenseConfig.checkoutURL != nil, appState.license.status == .trial || appState.license.status == .expired {
                                SettingsPillButton(title: tr("Suscribirme"), kind: .primary) { appState.openPurchasePage() }
                            }
                        }
                        SettingsRow(
                            title: tr("Sincronización"),
                            detail: tr("Próximamente. Vas a necesitar una cuenta."),
                            disabled: true
                        ) {
                            SettingsSwitch(isOn: .constant(false))
                        }
                    }
                }

                if account.profile != nil, let devices = appState.license.snapshot?.devices, !devices.isEmpty {
                    SettingsSection(tr("Dispositivos")) {
                        SettingsCard {
                            ForEach(devices) { device in
                                SettingsRow(
                                    title: device.name,
                                    detail: device.current ? tr("Este dispositivo") : trf("Última vez: %@", Date(timeIntervalSince1970: device.lastSeen / 1000).formatted(.dateTime.day().month(.abbreviated).locale(LanguageStore.shared.language.locale)))
                                ) {
                                    if !device.current {
                                        SettingsPillButton(title: tr("Quitar")) {
                                            Task { await appState.license.check(removing: device.id) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if account.profile != nil {
                    SettingsSection(tr("Zona de cuidado")) {
                        SettingsCard {
                            SettingsRow(
                                title: tr("Eliminar cuenta"),
                                detail: tr("Borra tu cuenta y sus datos en la nube. No borra los slots de esta Mac."),
                                destructive: true
                            ) {
                                SettingsPillButton(title: accountBusy ? tr("Eliminando…") : tr("Eliminar")) {
                                    requestDeleteAccount()
                                }
                                .disabled(accountBusy)
                            }
                        }
                    }
                }
            }
            .padding(.bottom, 8)
        }
        .scrollIndicators(.hidden)
    }

    /// Con email se pide directo la contraseña (esa tarjeta ya avisa que no se puede deshacer); con Apple o Google se confirma primero.
    private var subscriptionDetail: String {
        let locale = LanguageStore.shared.language.locale
        func date(_ ms: Double?) -> String {
            Date(timeIntervalSince1970: (ms ?? 0) / 1000).formatted(.dateTime.day().month(.abbreviated).year().locale(locale))
        }
        let license = appState.license
        guard LicenseConfig.isEnforced else { return tr("Próximamente: 30 días gratis y después USD 9,99 por año.") }
        switch license.status {
        case .trial?: return trf("Prueba gratis hasta el %@.", date(license.snapshot?.until))
        case .active?: return trf("Activa hasta el %@.", date(license.snapshot?.until))
        case .grace?: return trf("No pudimos cobrar la renovación. Tenés tiempo hasta el %@.", date(license.snapshot?.until))
        case .free?: return tr("Acceso sin costo. Gracias por ayudar a probar Slots.")
        case .expired?: return tr("Tu prueba terminó.")
        case .deviceLimit?: return tr("Llegaste al máximo de 3 dispositivos.")
        case .needsVerification?: return tr("Confirmá tu email para usar Slots.")
        case nil: return tr("Verificando…")
        }
    }

    private func pickPhoto() {
        let panel = NSOpenPanel()
        panel.allowedContentTypes = [.image]
        panel.allowsMultipleSelection = false
        panel.canChooseDirectories = false
        panel.level = NSWindow.Level(rawValue: NSWindow.Level.floating.rawValue + 5)
        if panel.runModal() == .OK, let url = panel.url {
            ProfilePhotoStore.shared.set(from: url)
        }
    }

    private func requestDeleteAccount() {
        guard let profile = appState.account.profile else { return }
        if profile.provider == .email {
            deleteAccount()
        } else {
            appState.confirm?(AppConfirmation(
                title: tr("¿Eliminar tu cuenta?"),
                message: tr("Se borra tu cuenta y sus datos en la nube. No se puede deshacer. Tus slots en esta Mac no se tocan."),
                confirmTitle: tr("Eliminar cuenta"),
                destructive: true
            ) { deleteAccount() })
        }
    }

    private func deleteAccount() {
        guard let profile = appState.account.profile else { return }
        accountBusy = true
        appState.suppressSettingsAutoClose(for: 600)
        Task {
            defer {
                accountBusy = false
                appState.setSettingsFloating?(true)
                appState.releaseSettingsAutoClose()
            }
            do {
                var password: String?
                if profile.provider == .email {
                    // Firebase pide la contraseña para confirmar: se pide con la tarjeta de la app.
                    password = await withCheckedContinuation { continuation in
                        guard let ask = appState.askDeletePassword else { continuation.resume(returning: nil); return }
                        ask { continuation.resume(returning: $0) }
                    }
                    guard password != nil else { return }
                }
                // Google abre el navegador: Ajustes se baja para que el navegador quede primero.
                if profile.provider == .google { appState.setSettingsFloating?(false) }
                try await appState.account.deleteAccount(password: password, presenting: NSApp.keyWindow)
                appState.showToast(tr("Cuenta eliminada"))
            } catch let failure as AccountService.Failure {
                if !failure.message.isEmpty { appState.showToast(failure.message) }
            } catch {
                appState.showToast(tr("No se pudo eliminar la cuenta. Probá de nuevo."))
            }
        }
    }

    private var permissionsTab: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                SettingsSection(tr("Accesibilidad")) {
                    SettingsCard {
                        SettingsRow(
                            title: tr("Estado"),
                            detail: tr("Hace falta para pegar automáticamente el ítem elegido en la app donde estabas.")
                        ) {
                            SettingsPermissionChip(granted: accessibilityTrusted) {
                                appState.suppressSettingsAutoClose()
                                AccessibilityPermission.requestAccessForPaste(focusWindow: appState.accessibilityPresentingWindow)
                            }
                        }
                        SettingsRow(title: accessibilityTrusted ? tr("Permiso concedido") : tr("Cómo darlo")) {
                            VStack(alignment: .trailing, spacing: 8) {
                                AccessibilityGrantSection(isTrusted: $accessibilityTrusted)
                            }
                        }
                    }
                }

                if !accessibilityTrusted {
                    SettingsNote(text: AccessibilityPermissionCopy.promptFirst)
                    if DevelopmentAppInstall.runsFromDerivedData {
                        SettingsNote(text: "Desde Xcode, macOS casi nunca muestra el aviso TCC: el botón principal copia a /Applications/Slots.app y relanza la app desde ahí.")
                    }
                }
            }
            .padding(.bottom, 8)
        }
        .scrollIndicators(.hidden)
        .onAppear { accessibilityTrusted = AccessibilityPermission.isTrusted }
        .onReceive(Timer.publish(every: 1.5, on: .main, in: .common).autoconnect()) { _ in
            accessibilityTrusted = AccessibilityPermission.isTrusted
        }
    }

    private static let privacyURL = URL(string: "https://getslots.app/privacy.html")!
    private static let iconAttributionURL = URL(string: "https://www.flaticon.es/iconos-gratis/reporte")!

    private func updateLaunchAtLogin(_ enabled: Bool) {
        var settings = AppSettings.load()
        settings.launchAtLogin = enabled
        settings.save()
        do {
            if enabled {
                try SMAppService.mainApp.register()
            } else {
                try SMAppService.mainApp.unregister()
            }
        } catch {
            appState.showToast(tr("No se pudo configurar inicio automático"))
        }
    }
}

/// Pill del menú lateral: 48 de alto, activa en negro.
struct SettingsSidebarItem: View {
    enum Badge { case none, ok, missing }

    let title: String
    let isSelected: Bool
    var badge: Badge = .none
    let action: () -> Void
    @State private var isHovering = false

    var body: some View {
        Button(action: action) {
            HStack {
                Text(title)
                    .font(SettingsStyle.medium(14))
                Spacer(minLength: 4)
                switch badge {
                case .none:
                    EmptyView()
                case .ok:
                    Image(systemName: "checkmark")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(SlotsColor.accionTexto)
                        .frame(width: 22, height: 22)
                        .background(Circle().fill(SlotsColor.naranja))
                case .missing:
                    Text("!")
                        .font(SettingsStyle.semibold(12))
                        .foregroundStyle(SlotsColor.accionTexto)
                        .frame(width: 22, height: 22)
                        .background(Circle().fill(SlotsColor.accionFondo))
                }
            }
            .padding(.horizontal, 16)
            .frame(height: 44)
            .foregroundStyle(isSelected ? SlotsColor.pillActivaTexto : SlotsColor.textoPrincipal)
            .background {
                Capsule(style: .continuous)
                    .fill(isSelected ? SlotsColor.pillActivaFondo : (isHovering ? SlotsColor.superficieAlta : SlotsColor.notaFondo))
            }
            .contentShape(Capsule(style: .continuous))
        }
        .buttonStyle(.plain)
        .onHover { isHovering = $0 }
    }
}


/// Nombre y apellido: texto libre. Se guarda solo al salir del campo (o al cerrar Ajustes), con un tilde dentro del campo.
private struct ProfileNameField: View {
    let account: AccountService
    let current: String
    @State private var text = ""
    @State private var saved = false
    @FocusState private var focused: Bool

    var body: some View {
        TextField("", text: $text, prompt: Text(tr("Tu nombre")).foregroundStyle(SlotsColor.textoSecundario.opacity(0.6)))
            .textFieldStyle(.plain)
            .font(SettingsStyle.regular(13))
            .foregroundStyle(SlotsColor.textoPrincipal)
            .focused($focused)
            .padding(.leading, 12)
            .padding(.trailing, 34)
            .frame(width: 230, height: 34)
            .background(RoundedRectangle(cornerRadius: 12, style: .continuous).fill(SettingsStyle.campo))
            .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(focused ? SlotsColor.naranja.opacity(0.6) : SettingsStyle.borde, lineWidth: 1))
            .overlay(alignment: .trailing) {
                Image(systemName: "checkmark")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(SlotsColor.naranja)
                    .padding(.trailing, 12)
                    .opacity(saved ? 1 : 0)
                    .scaleEffect(saved ? 1 : 0.6)
            }
            .onAppear { text = current }
            .onSubmit { save() }
            .onChange(of: focused) { _, isFocused in if !isFocused { save() } }
            .onDisappear { save() }
    }

    private func save() {
        let name = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard name != current else { return }
        Task {
            guard (try? await account.updateDisplayName(name)) != nil else { return }
            text = name
            withAnimation(.spring(response: 0.3, dampingFraction: 0.6)) { saved = true }
            try? await Task.sleep(for: .seconds(1.6))
            withAnimation(.easeOut(duration: 0.25)) { saved = false }
        }
    }
}
