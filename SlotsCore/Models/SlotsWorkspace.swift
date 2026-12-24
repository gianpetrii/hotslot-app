import Foundation

enum SlotKind: String, Codable, Sendable, CaseIterable {
    case text
    case link
    case image
    case color
    case file
    /// Slot sin contenido (recién creado o vaciado).
    case empty
}

/// Biblioteca de slots (Trabajo, Personal, …).
struct Library: Codable, Identifiable, Equatable, Sendable {
    var id: UUID
    var name: String
    var order: Int
    var createdAt: Date
    var updatedAt: Date

    static func defaults(now: Date = Date()) -> [Library] {
        #if os(iOS)
        // iPhone: sin bibliotecas de ejemplo. Hace falta una para guardar slots; la persona la renombra o crea las suyas.
        return [
            Library(id: UUID(uuidString: "A1000000-0000-4000-8000-000000000001")!, name: "Mis slots", order: 0, createdAt: now, updatedAt: now),
        ]
        #else
        return [
            Library(id: UUID(uuidString: "A1000000-0000-4000-8000-000000000001")!, name: "Trabajo", order: 0, createdAt: now, updatedAt: now),
            Library(id: UUID(uuidString: "A1000000-0000-4000-8000-000000000002")!, name: "Personal", order: 1, createdAt: now, updatedAt: now),
            Library(id: UUID(uuidString: "A1000000-0000-4000-8000-000000000003")!, name: "Clientes", order: 2, createdAt: now, updatedAt: now),
        ]
        #endif
    }
}

/// Slot persistido según `flujos.md` (macOS: 5 fijos por biblioteca).
struct SlotRecord: Codable, Identifiable, Equatable, Sendable {
    var id: UUID
    var libraryId: UUID
    /// Posición 1…5 en Mac.
    var order: Int
    var title: String
    var kind: SlotKind
    var textPayload: String?
    var imageFileName: String?
    var linkURL: String?
    var meta: String?
    /// Archivo guardado como referencia (`kind == .file`).
    var filePath: String? = nil
    var fileBookmark: Data? = nil
    /// Nombre del archivo. Viaja por iCloud; la ruta no: en otro dispositivo el slot se ve como «Solo en otro dispositivo».
    var fileName: String? = nil
    /// Fondo elegido en la card. `nil` es el predeterminado.
    var cardBackgroundHex: String? = nil
    var createdAt: Date
    var updatedAt: Date

    /// Guarda (o vacía) el contenido y deja coherentes el tipo, los datos y el resumen.
    /// El título y el fondo de la card no se tocan: vaciar un slot los conserva.
    /// Guardar en un slot vacío sin nombre propio (el nombre es opcional, mismo criterio que iOS):
    /// el texto común queda sin título; links, colores, imágenes y archivos toman uno automático.
    mutating func fill(with content: ClipContent, now: Date = Date()) {
        if clipContent() == nil, title.isEmpty || title == "Slot \(order)" {
            title = Self.automaticTitle(for: content)
        }
        setContent(content, now: now)
    }

    static func automaticTitle(for content: ClipContent) -> String {
        switch content {
        case .text(let string):
            let trimmed = string.trimmingCharacters(in: .whitespacesAndNewlines)
            if trimmed.lowercased().hasPrefix("http"), !trimmed.contains(where: \.isWhitespace),
               let host = URL(string: trimmed)?.host {
                return host.hasPrefix("www.") ? String(host.dropFirst(4)) : host
            }
            if trimmed.range(of: #"^#?[0-9A-Fa-f]{6}$"#, options: .regularExpression) != nil {
                return trimmed.hasPrefix("#") ? trimmed.uppercased() : "#\(trimmed.uppercased())"
            }
            return ""
        case .image:
            return tr("Imagen")
        case .file:
            return content.fileName
        }
    }

    mutating func setContent(_ content: ClipContent?, now: Date = Date()) {
        textPayload = nil
        imageFileName = nil
        filePath = nil
        fileBookmark = nil
        fileName = nil
        switch content {
        case nil:
            kind = .empty
            meta = nil
        case .text(let string):
            kind = string.hasPrefix("http") ? .link : .text
            textPayload = string
            let words = string.split { $0.isWhitespace || $0.isNewline }.count
            meta = "\(words) palabras"
        case .image(let fileName):
            kind = .image
            imageFileName = fileName
            meta = "Imagen"
        case .file(let path, let bookmark):
            kind = .file
            if path.hasPrefix(ClipContent.remoteOnlyPathPrefix) {
                // Archivo que está en otro dispositivo: se conserva solo el nombre.
                fileName = String(path.dropFirst(ClipContent.remoteOnlyPathPrefix.count))
            } else {
                filePath = path
                fileBookmark = bookmark
                fileName = (path as NSString).lastPathComponent
            }
            meta = content?.typeLabel
        }
        updatedAt = now
    }

    func clipContent() -> ClipContent? {
        switch kind {
        case .text, .link, .color:
            guard let textPayload, !textPayload.isEmpty else { return nil }
            return .text(textPayload)
        case .image:
            guard let imageFileName else { return nil }
            return .image(fileName: imageFileName)
        case .file:
            if let filePath, !filePath.isEmpty {
                return .file(path: filePath, bookmark: fileBookmark)
            }
            if let fileName, !fileName.isEmpty {
                return .file(path: ClipContent.remoteOnlyPathPrefix + fileName, bookmark: nil)
            }
            return nil
        case .empty:
            return nil
        }
    }
}

struct SlotsWorkspace: Codable, Equatable, Sendable {
    var libraries: [Library]
    var slots: [SlotRecord]
    var activeLibraryId: UUID
    var schemaVersion: Int = 1

    static func empty(now: Date = Date()) -> SlotsWorkspace {
        let libraries = Library.defaults(now: now)
        let active = libraries[0].id
        var slots: [SlotRecord] = []
        for library in libraries {
            for order in 1...SlotStore.slotCount {
                slots.append(
                    SlotRecord(
                        id: UUID(),
                        libraryId: library.id,
                        order: order,
                        title: "Slot \(order)",
                        kind: .empty,
                        textPayload: nil,
                        imageFileName: nil,
                        linkURL: nil,
                        meta: nil,
                        createdAt: now,
                        updatedAt: now
                    )
                )
            }
        }
        return SlotsWorkspace(libraries: libraries, slots: slots, activeLibraryId: active)
    }
}
