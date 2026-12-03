import Foundation
import Observation

/// Idiomas de la app. El español es el idioma de origen: las claves de `tr` son los textos en español.
enum AppLanguage: String, CaseIterable {
    case es, en

    /// Español si el sistema está en español; inglés en cualquier otro caso.
    static func systemDefault() -> AppLanguage {
        let first = (Locale.preferredLanguages.first ?? "en").lowercased()
        return first.hasPrefix("es") ? .es : .en
    }

    var locale: Locale { Locale(identifier: rawValue) }
}

/// Idioma actual. Es observable: las vistas que llaman a `tr` se redibujan solas al cambiarlo en Ajustes.
@Observable
final class LanguageStore: @unchecked Sendable {
    static let shared = LanguageStore()

    internal(set) var language: AppLanguage

    /// `nil` = seguir el idioma del sistema.
    var preference: AppLanguage? { AppSettings.load().language.flatMap(AppLanguage.init(rawValue:)) }

    private init() {
        language = AppSettings.load().language.flatMap(AppLanguage.init(rawValue:)) ?? .systemDefault()
    }

    /// `nil` vuelve al idioma del sistema.
    func choose(_ preference: AppLanguage?) {
        var settings = AppSettings.load()
        settings.language = preference?.rawValue
        settings.save()
        language = preference ?? .systemDefault()
    }
}

/// Texto en el idioma actual. La clave es el texto en español.
func tr(_ key: String) -> String {
    guard LanguageStore.shared.language == .en else { return key }
    return EnglishStrings.table[key] ?? key
}

/// Igual que `tr` para textos con datos: la clave usa `%@` (texto) o `%lld` (número).
func trf(_ key: String, _ args: CVarArg...) -> String {
    String(format: tr(key), arguments: args)
}
