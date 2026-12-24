import AppIntents
import Foundation
import SwiftUI
import WidgetKit

/// Lectura de solo lectura de las bibliotecas y slots, para atajos, controles y widgets.
/// Abre la misma base del App Group sin iCloud y sin escribir nada.
@MainActor
enum WorkspaceSnapshot {
    static func load() -> SlotsWorkspace? {
        WorkspaceDatabase(syncsWithCloud: false)?.load(mergingDuplicates: false)
    }

    static func sortedLibraries(_ workspace: SlotsWorkspace) -> [Library] {
        workspace.libraries.sorted { $0.order < $1.order }
    }

    static func sortedSlots(in libraryId: UUID, _ workspace: SlotsWorkspace) -> [SlotRecord] {
        workspace.slots.filter { $0.libraryId == libraryId }.sorted { $0.order < $1.order }
    }
}

// MARK: - Entidades

/// Un slot con contenido, para elegirlo en Atajos, controles y widgets.
struct SlotAppEntity: AppEntity {
    static let typeDisplayRepresentation = TypeDisplayRepresentation(name: "Slot")
    static let defaultQuery = SlotEntityQuery()

    var id: UUID
    var title: String
    var libraryName: String

    var displayRepresentation: DisplayRepresentation {
        DisplayRepresentation(title: "\(title)", subtitle: "\(libraryName)")
    }

    /// Slot que no existe: lo usa el control sin configurar.
    static let missing = SlotAppEntity(id: UUID(uuidString: "00000000-0000-0000-0000-000000000000")!, title: "Elegir slot", libraryName: "")

    init(id: UUID, title: String, libraryName: String) {
        self.id = id
        self.title = title
        self.libraryName = libraryName
    }

    init(_ record: SlotRecord, libraryName: String) {
        let title = record.title.trimmingCharacters(in: .whitespacesAndNewlines)
        // Sin nombre (a propósito): se muestra el comienzo del contenido, para reconocerlo en widgets y Atajos.
        let fallback = record.clipContent().map { String($0.previewText.prefix(40)) } ?? "Slot \(record.order)"
        self.init(id: record.id, title: title.isEmpty ? fallback : title, libraryName: libraryName)
    }

    /// Todos los slots con contenido, por biblioteca y posición.
    @MainActor static func all() -> [SlotAppEntity] {
        guard let workspace = WorkspaceSnapshot.load() else { return [] }
        return WorkspaceSnapshot.sortedLibraries(workspace).flatMap { library in
            WorkspaceSnapshot.sortedSlots(in: library.id, workspace)
                .filter { $0.clipContent() != nil }
                .map { SlotAppEntity($0, libraryName: library.name) }
        }
    }
}

struct SlotEntityQuery: EntityQuery, EntityStringQuery {
    @MainActor func entities(for identifiers: [UUID]) async throws -> [SlotAppEntity] {
        SlotAppEntity.all().filter { identifiers.contains($0.id) }
    }

    @MainActor func entities(matching string: String) async throws -> [SlotAppEntity] {
        SlotAppEntity.all().filter {
            $0.title.localizedCaseInsensitiveContains(string) || $0.libraryName.localizedCaseInsensitiveContains(string)
        }
    }

    @MainActor func suggestedEntities() async throws -> [SlotAppEntity] {
        SlotAppEntity.all()
    }
}

/// Una biblioteca, para elegirla en el widget.
struct LibraryAppEntity: AppEntity {
    static let typeDisplayRepresentation = TypeDisplayRepresentation(name: "Biblioteca")
    static let defaultQuery = LibraryEntityQuery()

    var id: UUID
    var name: String

    var displayRepresentation: DisplayRepresentation { DisplayRepresentation(title: "\(name)") }

    @MainActor static func all() -> [LibraryAppEntity] {
        guard let workspace = WorkspaceSnapshot.load() else { return [] }
        return WorkspaceSnapshot.sortedLibraries(workspace).map { LibraryAppEntity(id: $0.id, name: $0.name) }
    }
}

struct LibraryEntityQuery: EntityQuery {
    @MainActor func entities(for identifiers: [UUID]) async throws -> [LibraryAppEntity] {
        LibraryAppEntity.all().filter { identifiers.contains($0.id) }
    }

    @MainActor func suggestedEntities() async throws -> [LibraryAppEntity] {
        LibraryAppEntity.all()
    }
}

// MARK: - Intents

/// «Abrir Slots»: para Atajos, Siri, Spotlight, Back Tap, el Botón de Acción y el Centro de Control.
struct OpenSlotsIntent: AppIntent {
    static let title: LocalizedStringResource = "Abrir Slots"
    static let description = IntentDescription("Abre Slots para ver todos tus slots.")
    static let openAppWhenRun = true

    init() {}

    func perform() async throws -> some IntentResult {
        .result()
    }
}

/// «Copiar slot»: copia el slot elegido al portapapeles sin abrir la app.
struct CopySlotIntent: AppIntent {
    static let title: LocalizedStringResource = "Copiar slot"
    static let description = IntentDescription("Copia un slot al portapapeles para pegarlo en otra app.")

    @Parameter(title: "Slot")
    var slot: SlotAppEntity

    static var parameterSummary: some ParameterSummary {
        Summary("Copiar \(\.$slot)")
    }

    init() {}

    init(slot: SlotAppEntity) {
        self.slot = slot
    }

    @MainActor
    func perform() async throws -> some IntentResult & ProvidesDialog & ShowsSnippetView {
        guard let workspace = WorkspaceSnapshot.load(),
              let record = workspace.slots.first(where: { $0.id == slot.id }) else {
            return .result(dialog: "Ese slot ya no existe.", view: CopiedSnippetView(label: "No se pudo copiar", detail: "Ese slot ya no existe", isError: true))
        }
        if record.clipContent()?.isRemoteOnlyFile == true {
            return .result(dialog: "Ese archivo está solo en otro dispositivo.", view: CopiedSnippetView(label: "No se pudo copiar", detail: "Solo en otro dispositivo", isError: true))
        }
        guard SlotClipboard.copy(record) else {
            return .result(dialog: "No se pudo copiar.", view: CopiedSnippetView(label: "No se pudo copiar", detail: slot.title, isError: true))
        }
        return .result(dialog: "Copiado", view: CopiedSnippetView(label: "Copiado", detail: slot.title, isError: false))
    }
}

/// Tarjeta que muestra Atajos al copiar: la misma del aviso «Copiado» de la app.
struct CopiedSnippetView: View {
    let label: String
    let detail: String
    let isError: Bool

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: isError ? "exclamationmark" : "checkmark")
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(isError ? Color(red: 0.77, green: 0.15, blue: 0.1) : Color(red: 0.89, green: 0.31, blue: 0.11))
                .frame(width: 28, height: 28)
                .background(.white, in: Circle())
            VStack(alignment: .leading, spacing: 1) {
                Text(label).font(.custom("InterTight-SemiBold", size: 16))
                Text(detail).font(.custom("InterTight-Medium", size: 14)).opacity(0.8).lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .foregroundStyle(.white)
        .padding(14)
        .background(isError ? Color(red: 0.17, green: 0.17, blue: 0.17) : Color(red: 0.89, green: 0.31, blue: 0.11),
                    in: RoundedRectangle(cornerRadius: 22, style: .continuous))
        .padding(8)
    }
}

/// Copia desde un widget sin abrir la app. Deja marcado qué slot se tocó para que el widget muestre «Copiado».
struct CopySlotFromWidgetIntent: AppIntent {
    static let title: LocalizedStringResource = "Copiar slot desde el widget"
    static let isDiscoverable = false

    /// Dónde se anota el último slot copiado desde un widget (App Group).
    static let copiedKey = "widget.lastCopied"

    @Parameter(title: "Slot")
    var slot: SlotAppEntity

    init() {}

    init(slot: SlotAppEntity) {
        self.slot = slot
    }

    @MainActor
    func perform() async throws -> some IntentResult {
        if let workspace = WorkspaceSnapshot.load(),
           let record = workspace.slots.first(where: { $0.id == slot.id }),
           record.clipContent()?.isRemoteOnlyFile != true,
           SlotClipboard.copy(record) {
            UserDefaults(suiteName: AppSupportDirectory.appGroupID)?
                .set("\(slot.id.uuidString)|\(Date().timeIntervalSince1970)", forKey: Self.copiedKey)
        }
        WidgetCenter.shared.reloadAllTimelines()
        return .result()
    }
}

/// «Guardar en el historial»: guarda en el historial de Slots lo que recibe.
/// iOS no deja que una app lea el portapapeles en segundo plano, pero Atajos sí. Por eso se usa en un atajo:
/// «Obtener portapapeles» y después esta acción. Ese atajo se asigna a Tocar atrás o al Botón de Acción.
struct SaveClipboardToHistoryIntent: AppIntent {
    static let title: LocalizedStringResource = "Guardar en el historial"
    static let description = IntentDescription("Guarda en el historial de Slots lo que le pases, por ejemplo el portapapeles. Usalo después de «Obtener portapapeles».")

    /// Solo imagen y texto: si se acepta también «URL», Atajos intenta descargar la página del link
    /// (y pide permiso para cargar contenido de internet) en vez de pasar la dirección como texto.
    @Parameter(title: "Contenido", supportedContentTypes: [.image, .plainText])
    var content: IntentFile?

    /// Texto o link. Es el camino confiable para los links: Atajos convierte un link a texto con su dirección.
    @Parameter(title: "Texto")
    var text: String?

    static var parameterSummary: some ParameterSummary {
        Summary("Guardar \(\.$text) en el historial") {
            \.$content
        }
    }

    init() {}

    @MainActor
    func perform() async throws -> some IntentResult {
        let result: ClipboardHistory.CaptureResult
        var detail = ""
        let typed = text?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let isImageFile = content?.type?.conforms(to: .image) == true
        if let content, isImageFile {
            // Una imagen siempre gana: algunos tipos se convierten también a texto («Imagen»).
            detail = "imagen, \(content.data.count) bytes"
            result = ClipboardHistory.save(data: content.data, isImage: true)
        } else if !typed.isEmpty {
            detail = "texto, \(typed.count) caracteres"
            result = ClipboardHistory.save(data: Data(typed.utf8), isImage: false)
        } else if let content {
            var data = content.data
            if ClipboardHistory.text(from: data) == nil {
                if let url = content.fileURL, !url.isFileURL {
                    data = Data(url.absoluteString.utf8)
                } else if let fileURL = content.fileURL, let local = try? Data(contentsOf: fileURL) {
                    data = local
                }
            }
            detail = "archivo \(content.type?.identifier ?? "sin tipo"), \(content.data.count) bytes"
            result = ClipboardHistory.save(data: data, isImage: false)
        } else {
            // Sin nada, intenta leer el portapapeles: solo funciona con Slots en primer plano.
            result = ClipboardHistory.capture()
            detail = "no llegó texto ni archivo: revisá que la acción tenga el Portapapeles en «Texto»"
        }
        // Al guardar no se muestra nada propio: Atajos ya avisa con el nombre del atajo. Solo se informa si falló.
        switch result {
        case .saved, .duplicate: return .result()
        case .empty: throw HistoryError.empty(detail)
        case .sensitive: throw HistoryError.sensitive
        }
    }
}

enum HistoryError: Error, CustomLocalizedStringResourceConvertible {
    case empty(String), sensitive

    var localizedStringResource: LocalizedStringResource {
        switch self {
        case .empty(let detail): return "No hay nada copiado para guardar. (\(detail))"
        case .sensitive: return "No se guardó: es contenido sensible."
        }
    }
}

/// Atajo ya armado para guardar el portapapeles en el historial. La persona lo agrega con un toque.
enum HistoryShortcut {
    static let url = URL(string: "https://www.icloud.com/shortcuts/260716daa5614e7094f35151b40d572a")!
}
