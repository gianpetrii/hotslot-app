import Foundation

/// Qué hace un clic en un slot o en un ítem del historial.
enum ClickItemAction: String, Codable, CaseIterable, Identifiable {
    case copyToClipboard
    case pasteAtFocus

    var id: String { rawValue }

    var title: String {
        switch self {
        case .copyToClipboard: return tr("Copiar al portapapeles")
        case .pasteAtFocus: return tr("Pegar donde estaba el cursor")
        }
    }

    var caption: String {
        switch self {
        case .copyToClipboard:
            return tr("El clic deja el contenido copiado; lo pegás vos con ⌘V donde quieras. Los atajos de teclado siguen pegando solos.")
        case .pasteAtFocus:
            return tr("El clic pega en la app que tenías delante, igual que los atajos. Hace falta permiso de Accesibilidad.")
        }
    }
}

/// Preferencias de la app persistidas en UserDefaults.
struct AppSettings: Codable, Equatable {
    var historyLimit: Int
    var launchAtLogin: Bool
    var playSoundOnPaste: Bool
    var showNotchNotice: Bool
    /// Barra que baja desde el notch al pasar el mouse.
    var showNotchShelf: Bool
    /// Segundos que el mouse tiene que quedarse sobre el notch para que se abra la barra.
    var notchHoverDelay: Double
    var clickItemAction: ClickItemAction
    var debugClipboard: Bool
    var hasCompletedOnboarding: Bool
    var hasSeenMenuBarHint: Bool
    /// El tutorial de primera vez ya se vio (o se salteó).
    var tutorialVisto: Bool
    var firstInstallDate: Date?
    var licenseKey: String?
    var isLicensed: Bool
    var confirmLibraryDelete: Bool
    /// Uso anónimo opcional (TelemetryDeck). Apagado hasta que la persona lo activa.
    var analyticsEnabled: Bool
    var hasAnsweredAnalyticsPrompt: Bool
    /// `nil` = idioma del sistema; si no, "es" o "en".
    var language: String?
    /// `nil` = apariencia del sistema (Automático); si no, "light" o "dark".
    var appearance: String?

    static let `default` = AppSettings(
        historyLimit: 50,
        launchAtLogin: false,
        playSoundOnPaste: true,
        showNotchNotice: true,
        clickItemAction: .copyToClipboard,
        debugClipboard: false,
        hasCompletedOnboarding: false,
        hasSeenMenuBarHint: false,
        tutorialVisto: false,
        firstInstallDate: nil,
        licenseKey: nil,
        isLicensed: false
    )

    private enum Keys {
        static let storage = "com.hotslot.appSettings"
    }

    private enum CodingKeys: String, CodingKey {
        case historyLimit, launchAtLogin, playSoundOnPaste, showNotchNotice, showNotchShelf, notchHoverDelay, clickItemAction, debugClipboard, hasCompletedOnboarding, hasSeenMenuBarHint
        case tutorialVisto, language, appearance, firstInstallDate, licenseKey, isLicensed, confirmLibraryDelete, analyticsEnabled, hasAnsweredAnalyticsPrompt
    }

    init(
        historyLimit: Int,
        launchAtLogin: Bool,
        playSoundOnPaste: Bool,
        showNotchNotice: Bool = true,
        showNotchShelf: Bool = true,
        notchHoverDelay: Double = 0.3,
        clickItemAction: ClickItemAction = .copyToClipboard,
        debugClipboard: Bool,
        hasCompletedOnboarding: Bool,
        hasSeenMenuBarHint: Bool = false,
        tutorialVisto: Bool = false,
        firstInstallDate: Date? = nil,
        licenseKey: String? = nil,
        isLicensed: Bool = false,
        confirmLibraryDelete: Bool = true,
        analyticsEnabled: Bool = false,
        hasAnsweredAnalyticsPrompt: Bool = false,
        language: String? = nil
    ) {
        self.historyLimit = historyLimit
        self.launchAtLogin = launchAtLogin
        self.playSoundOnPaste = playSoundOnPaste
        self.showNotchNotice = showNotchNotice
        self.showNotchShelf = showNotchShelf
        self.notchHoverDelay = notchHoverDelay
        self.clickItemAction = clickItemAction
        self.debugClipboard = debugClipboard
        self.hasCompletedOnboarding = hasCompletedOnboarding
        self.hasSeenMenuBarHint = hasSeenMenuBarHint
        self.tutorialVisto = tutorialVisto
        self.firstInstallDate = firstInstallDate
        self.licenseKey = licenseKey
        self.isLicensed = isLicensed
        self.confirmLibraryDelete = confirmLibraryDelete
        self.analyticsEnabled = analyticsEnabled
        self.hasAnsweredAnalyticsPrompt = hasAnsweredAnalyticsPrompt
        self.language = language
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        historyLimit = try container.decodeIfPresent(Int.self, forKey: .historyLimit) ?? 50
        launchAtLogin = try container.decodeIfPresent(Bool.self, forKey: .launchAtLogin) ?? false
        playSoundOnPaste = try container.decodeIfPresent(Bool.self, forKey: .playSoundOnPaste) ?? true
        showNotchNotice = try container.decodeIfPresent(Bool.self, forKey: .showNotchNotice) ?? true
        showNotchShelf = try container.decodeIfPresent(Bool.self, forKey: .showNotchShelf) ?? true
        notchHoverDelay = try container.decodeIfPresent(Double.self, forKey: .notchHoverDelay) ?? 0.3
        clickItemAction = try container.decodeIfPresent(ClickItemAction.self, forKey: .clickItemAction) ?? .copyToClipboard
        debugClipboard = try container.decodeIfPresent(Bool.self, forKey: .debugClipboard) ?? false
        hasCompletedOnboarding = try container.decodeIfPresent(Bool.self, forKey: .hasCompletedOnboarding) ?? false
        hasSeenMenuBarHint = try container.decodeIfPresent(Bool.self, forKey: .hasSeenMenuBarHint) ?? false
        // Quien ya usaba Slots antes del tutorial no lo ve solo.
        tutorialVisto = try container.decodeIfPresent(Bool.self, forKey: .tutorialVisto) ?? hasCompletedOnboarding
        firstInstallDate = try container.decodeIfPresent(Date.self, forKey: .firstInstallDate)
        licenseKey = try container.decodeIfPresent(String.self, forKey: .licenseKey)
        isLicensed = try container.decodeIfPresent(Bool.self, forKey: .isLicensed) ?? false
        confirmLibraryDelete = try container.decodeIfPresent(Bool.self, forKey: .confirmLibraryDelete) ?? true
        analyticsEnabled = try container.decodeIfPresent(Bool.self, forKey: .analyticsEnabled) ?? false
        hasAnsweredAnalyticsPrompt = try container.decodeIfPresent(Bool.self, forKey: .hasAnsweredAnalyticsPrompt) ?? false
        language = try container.decodeIfPresent(String.self, forKey: .language)
        appearance = try container.decodeIfPresent(String.self, forKey: .appearance)
    }

    static func load() -> AppSettings {
        guard let data = UserDefaults.standard.data(forKey: Keys.storage),
              let settings = try? JSONDecoder().decode(AppSettings.self, from: data) else {
            return .default
        }
        return settings
    }

    func save() {
        guard let data = try? JSONEncoder().encode(self) else { return }
        UserDefaults.standard.set(data, forKey: Keys.storage)
    }
}

extension Notification.Name {
    /// Se publica al activar o desactivar la barra del notch en Ajustes.
    static let notchShelfSettingChanged = Notification.Name("com.hotslot.notchShelfSettingChanged")
}
