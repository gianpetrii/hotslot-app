import SwiftUI

/// Textos de una card de slot: el tipo, el dato y el título.
enum SlotCardText {
    /// Primera línea: el tipo de contenido.
    static func kindLabel(_ slot: SlotRecord) -> String {
        guard let content = slot.clipContent() else { return "Slot \(slot.order)" }
        switch content {
        case .text(let string):
            if hexColor(string) != nil { return "Color" }
            return slot.kind == .link ? "Link" : tr("Texto")
        case .image: return tr("Imagen")
        case .file: return content.isFolder ? tr("Carpeta") : tr("Archivo")
        }
    }

    /// Segunda línea: dominio, cantidad de palabras, medidas, etc.
    static func detail(_ slot: SlotRecord) -> String {
        guard let content = slot.clipContent() else { return tr("Vacío") }
        switch content {
        case .text(let string):
            let trimmed = string.trimmingCharacters(in: .whitespacesAndNewlines)
            if let hex = hexColor(trimmed) { return hex }
            if slot.kind == .link, let host = URL(string: trimmed)?.host {
                return host.hasPrefix("www.") ? String(host.dropFirst(4)) : host
            }
            let words = trimmed.split { $0.isWhitespace || $0.isNewline }.count
            return words == 1 ? tr("1 palabra") : trf("%lld palabras", words)
        case .image(let fileName):
            guard let size = SlotImageLoader.pixelSize(fileName: fileName) else { return "" }
            return "\(Int(size.width)) × \(Int(size.height))"
        case .file:
            return content.fileDetail
        }
    }

    /// Título para mostrar. Un slot con contenido y sin nombre (a propósito) devuelve vacío; uno vacío siempre muestra «Slot N».
    static func title(_ slot: SlotRecord) -> String {
        let title = slot.title.trimmingCharacters(in: .whitespacesAndNewlines)
        if title.isEmpty { return slot.clipContent() == nil ? "Slot \(slot.order)" : "" }
        return title
    }

    /// Título para lectores de pantalla y mensajes: nunca vacío.
    static func spokenTitle(_ slot: SlotRecord) -> String {
        let title = title(slot)
        if !title.isEmpty { return title }
        if let preview = preview(slot) { return String(preview.prefix(40)) }
        return kindLabel(slot)
    }

    /// Texto de la card: el contenido hasta cierto punto, en lugar del conteo de palabras. `nil` si no es un texto común.
    static func preview(_ slot: SlotRecord) -> String? {
        guard case .text(let string)? = slot.clipContent(), slot.kind != .link else { return nil }
        let trimmed = string.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty || hexColor(trimmed) != nil { return nil }
        // Colapsa saltos de línea repetidos y limita el largo para no armar vistas enormes.
        let collapsed = trimmed.replacingOccurrences(of: "\n{2,}", with: "\n", options: .regularExpression)
        return String(collapsed.prefix(400))
    }

    /// El nombre que le puso la persona, o `nil` si sigue con el de arranque («Slot 3»).
    static func customTitle(_ slot: SlotRecord) -> String? {
        let title = slot.title.trimmingCharacters(in: .whitespacesAndNewlines)
        return title.isEmpty || title == "Slot \(slot.order)" ? nil : title
    }

    /// `#RRGGBB` normalizado si el texto es un color hex.
    static func hexColor(_ string: String) -> String? { HexColor.normalized(string) }
}
