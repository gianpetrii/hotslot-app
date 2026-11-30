import UIKit
import UniformTypeIdentifiers

/// Un ítem del historial del iPhone: lo que la persona guardó del portapapeles.
struct ClipboardEntry: Codable, Identifiable, Equatable, Sendable {
    enum Kind: String, Codable, Sendable { case text, image }

    var id = UUID()
    var kind: Kind
    var text: String?
    var imageFileName: String?
    var createdAt = Date()
}

/// Historial propio del iPhone. Vive solo en este dispositivo (App Group), no se sincroniza y es independiente
/// del historial del Mac. iOS no deja escuchar el portapapeles en segundo plano: un ítem entra cuando la persona
/// lo pide (Tocar atrás, Botón de Acción, Centro de Control, Atajos o el botón de la hoja del historial).
enum ClipboardHistory {
    enum CaptureResult {
        case saved(ClipboardEntry)
        /// El portapapeles no cambió desde la última vez, o es igual al último ítem.
        case duplicate
        case empty
        /// Lo marcó como sensible un administrador de contraseñas y la persona pidió ignorarlo.
        case sensitive
    }

    static let defaultLimit = 50
    static let limitKey = "history.limit"
    static let skipSensitiveKey = "history.skipSensitive"
    private static let changeCountKey = "history.lastChangeCount"

    static var defaults: UserDefaults { UserDefaults(suiteName: AppSupportDirectory.appGroupID) ?? .standard }

    static var limit: Int {
        let stored = defaults.integer(forKey: limitKey)
        return stored > 0 ? stored : defaultLimit
    }

    /// Apagado por defecto: lo decide la persona en Ajustes.
    static var skipsSensitive: Bool { defaults.bool(forKey: skipSensitiveKey) }

    private static var file: URL { AppSupportDirectory.root.appendingPathComponent("clipboard-history.json") }

    // MARK: - Lectura y escritura

    static func load() -> [ClipboardEntry] {
        guard let data = try? Data(contentsOf: file),
              let entries = try? JSONDecoder().decode([ClipboardEntry].self, from: data) else { return [] }
        return entries
    }

    private static func write(_ entries: [ClipboardEntry]) {
        guard let data = try? JSONEncoder().encode(entries) else { return }
        try? data.write(to: file, options: .atomic)
    }

    static func imageURL(for entry: ClipboardEntry) -> URL? {
        entry.imageFileName.map { AppSupportDirectory.images.appendingPathComponent($0) }
    }

    // MARK: - Captura

    /// Lee el portapapeles y lo agrega arriba del historial. Detectar qué hay no pide permiso; leerlo sí
    /// (salvo que la persona haya elegido «Permitir» en Ajustes).
    @discardableResult
    static func capture() -> CaptureResult {
        let pasteboard = UIPasteboard.general
        let count = pasteboard.changeCount
        if defaults.object(forKey: changeCountKey) as? Int == count { return .duplicate }
        guard pasteboard.hasStrings || pasteboard.hasURLs || pasteboard.hasImages else { return .empty }

        if skipsSensitive,
           pasteboard.contains(pasteboardTypes: ["org.nspasteboard.ConcealedType", "org.nspasteboard.TransientType"]) {
            defaults.set(count, forKey: changeCountKey)
            return .sensitive
        }

        var entry: ClipboardEntry?
        if pasteboard.hasImages, let image = pasteboard.image, let name = saveImage(image) {
            entry = ClipboardEntry(kind: .image, imageFileName: name)
        } else if pasteboard.hasURLs, let url = pasteboard.url, !url.isFileURL {
            entry = ClipboardEntry(kind: .text, text: url.absoluteString)
        } else if let string = pasteboard.string?.trimmingCharacters(in: .whitespacesAndNewlines), !string.isEmpty {
            entry = ClipboardEntry(kind: .text, text: string)
        }
        guard let entry else { return .empty }
        defaults.set(count, forKey: changeCountKey)
        return insert(entry)
    }

    /// Guarda contenido que llega ya leído, por ejemplo desde un atajo de la app Atajos
    /// («Obtener portapapeles» + «Guardar en el historial»). Atajos lee el portapapeles sin avisos
    /// y funciona en segundo plano; una app suelta no puede.
    @discardableResult
    static func save(data: Data, isImage: Bool) -> CaptureResult {
        if isImage {
            guard let image = UIImage(data: data), let name = saveImage(image) else { return .empty }
            return insert(ClipboardEntry(kind: .image, imageFileName: name))
        }
        guard let string = text(from: data) else { return .empty }
        return insert(ClipboardEntry(kind: .text, text: string))
    }

    /// Texto de lo que manda Atajos. Un link puede llegar como texto plano, como archivo `.webloc`
    /// (lista de propiedades con «URL») o como acceso directo de internet (`URL=`).
    static func text(from data: Data) -> String? {
        if let plist = try? PropertyListSerialization.propertyList(from: data, format: nil) as? [String: Any],
           let url = plist["URL"] as? String, !url.isEmpty {
            return url
        }
        let encodings: [String.Encoding] = [.utf8, .utf16, .isoLatin1]
        for encoding in encodings {
            guard let raw = String(data: data, encoding: encoding) else { continue }
            if let line = raw.split(whereSeparator: \.isNewline).first(where: { $0.hasPrefix("URL=") }) {
                return String(line.dropFirst(4)).trimmingCharacters(in: .whitespacesAndNewlines)
            }
            let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            if !trimmed.isEmpty { return trimmed }
        }
        return nil
    }

    private static func insert(_ entry: ClipboardEntry) -> CaptureResult {
        var entries = load()
        if entry.kind == .text, entries.first?.text == entry.text { return .duplicate }
        entries.insert(entry, at: 0)
        write(trimmed(entries))
        return .saved(entry)
    }

    private static func trimmed(_ entries: [ClipboardEntry]) -> [ClipboardEntry] {
        guard entries.count > limit else { return entries }
        for old in entries[limit...] { removeFile(of: old) }
        return Array(entries.prefix(limit))
    }

    /// Aplica un límite nuevo de Ajustes.
    static func enforceLimit() { write(trimmed(load())) }

    private static func saveImage(_ image: UIImage) -> String? {
        guard let data = image.jpegData(compressionQuality: 0.9) else { return nil }
        let name = "history-\(UUID().uuidString).jpg"
        guard (try? data.write(to: AppSupportDirectory.images.appendingPathComponent(name), options: .atomic)) != nil else { return nil }
        return name
    }

    private static func removeFile(of entry: ClipboardEntry) {
        if let url = imageURL(for: entry) { try? FileManager.default.removeItem(at: url) }
    }

    #if DEBUG
    /// Solo para las capturas de la App Store.
    static func debugReplace(with entries: [ClipboardEntry]) { write(entries) }
    #endif

    // MARK: - Acciones

    static func delete(id: UUID) {
        var entries = load()
        guard let index = entries.firstIndex(where: { $0.id == id }) else { return }
        removeFile(of: entries[index])
        entries.remove(at: index)
        write(entries)
    }

    static func clear() {
        load().forEach(removeFile(of:))
        write([])
    }

    /// Vuelve a poner el ítem en el portapapeles. Copiar no pide permiso.
    @discardableResult
    static func copyToPasteboard(_ entry: ClipboardEntry) -> Bool {
        let pasteboard = UIPasteboard.general
        switch entry.kind {
        case .text:
            guard let text = entry.text else { return false }
            pasteboard.string = text
        case .image:
            guard let url = imageURL(for: entry), let data = try? Data(contentsOf: url) else { return false }
            pasteboard.setData(data, forPasteboardType: UTType.jpeg.identifier)
        }
        // Lo que acabamos de copiar nosotros no cuenta como un ítem nuevo.
        defaults.set(pasteboard.changeCount, forKey: changeCountKey)
        return true
    }

    /// Contenido para crear un slot desde el historial. Las imágenes se copian: el slot tiene su propio archivo.
    static func slotContent(for entry: ClipboardEntry) -> ClipContent? {
        switch entry.kind {
        case .text:
            return entry.text.map { .text($0) }
        case .image:
            guard let source = imageURL(for: entry) else { return nil }
            let name = "\(UUID().uuidString).jpg"
            let destination = AppSupportDirectory.images.appendingPathComponent(name)
            guard (try? FileManager.default.copyItem(at: source, to: destination)) != nil else { return nil }
            return .image(fileName: name)
        }
    }
}
