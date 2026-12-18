import Foundation
import Observation

/// Idiomas de la app. El español es el idioma de origen: las claves de `tr` son los textos en español.
enum AppLanguage: String, CaseIterable, Identifiable {
    case es, en

    var id: String { rawValue }

    /// Español si el iPhone está en español; inglés en cualquier otro caso.
    static func systemDefault() -> AppLanguage {
        let first = (Locale.preferredLanguages.first ?? "en").lowercased()
        return first.hasPrefix("es") ? .es : .en
    }

    var locale: Locale { Locale(identifier: rawValue) }

    var title: String { self == .es ? "Español" : "English" }
}

/// Idioma actual. Es observable: las vistas que llaman a `tr` se redibujan solas al cambiarlo en Ajustes.
/// La elección se guarda solo en este dispositivo, en el grupo de la app para que la lean también los widgets y los atajos.
@Observable
final class LanguageStore: @unchecked Sendable {
    static let shared = LanguageStore()
    static let storageKey = "slots.language"

    private static var defaults: UserDefaults { UserDefaults(suiteName: "group.com.hotslot.app") ?? .standard }

    internal(set) var language: AppLanguage

    /// `nil` = seguir el idioma del iPhone.
    var preference: AppLanguage? { Self.defaults.string(forKey: Self.storageKey).flatMap(AppLanguage.init(rawValue:)) }

    private init() {
        language = Self.defaults.string(forKey: Self.storageKey).flatMap(AppLanguage.init(rawValue:)) ?? .systemDefault()
    }

    /// `nil` vuelve al idioma del iPhone.
    func choose(_ preference: AppLanguage?) {
        if let preference {
            Self.defaults.set(preference.rawValue, forKey: Self.storageKey)
        } else {
            Self.defaults.removeObject(forKey: Self.storageKey)
        }
        language = preference ?? .systemDefault()
    }
}

private let englishTable: [String: String] = EnglishStrings.table.merging(EnglishStringsIOS.table) { _, ios in ios }

/// Texto en el idioma actual. La clave es el texto en español.
func tr(_ key: String) -> String {
    guard LanguageStore.shared.language == .en else { return key }
    return englishTable[key] ?? key
}

/// Igual que `tr` para textos con datos: la clave usa `%@` (texto) o `%lld` (número).
func trf(_ key: String, _ args: CVarArg...) -> String {
    String(format: tr(key), locale: LanguageStore.shared.language.locale, arguments: args)
}
