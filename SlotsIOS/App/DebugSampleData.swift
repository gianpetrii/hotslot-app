#if DEBUG
import UIKit

/// Datos de ejemplo del handoff para probar pantallas. Solo en Debug, con el argumento `-slotsSampleData`.
enum DebugSampleData {
    @MainActor
    static func loadIfRequested(into store: LibraryWorkspaceStore) {
        guard ProcessInfo.processInfo.arguments.contains("-slotsSampleData") else { return }
        let libraryId = store.workspace.activeLibraryId
        guard !store.slots(for: libraryId).contains(where: { $0.title == "Mi portfolio" }) else { return }

        var items: [(String, ClipContent, String?)] = []
        if let image = saveImage(size: CGSize(width: 1080, height: 1350), name: "ejemplo-flyer.png") {
            items.append(("Flyer Expo", image, nil))
        }
        items.append(("Mi portfolio", .text("https://www.behance.net/estudio"), nil))
        items.append(("Pedido de presupuesto", .text("Hola, gracias por escribir. Para pasarte un presupuesto necesito saber qué piezas necesitás y para cuándo."), nil))
        items.append(("Dirección estudio", .text("Echeverría 752"), nil))
        if let image = saveImage(size: CGSize(width: 1920, height: 1080), name: "ejemplo-story.png") {
            items.append(("Story Expo", image, nil))
        }
        items.append(("Gracias por escribir", .text("Gracias por escribir, te respondo en el día."), "#1C1C1C"))
        items.append(("Link de la reunión", .text("https://meet.google.com/abc-defg-hij"), nil))
        items.append(("Naranja de marca", .text("#E2501D"), nil))
        items.append(("Contrato.pdf", .file(path: ClipContent.remoteOnlyPathPrefix + "Contrato.pdf", bookmark: nil), nil))

        for (title, content, background) in items {
            guard let order = store.addSlot(toLibraryId: libraryId, content: content, title: title) else { continue }
            if let background {
                store.updateActiveSlot(order: order) { $0.cardBackgroundHex = background }
            }
        }
    }

    /// Datos para las capturas de la App Store. Solo Debug, con `-slotsScreenshotData`.
    @MainActor
    static func loadScreenshotsIfRequested(into store: LibraryWorkspaceStore) {
        guard ProcessInfo.processInfo.arguments.contains("-slotsScreenshotData") else { return }
        let first = store.workspace.libraries.sorted { $0.order < $1.order }.first
        guard let first, first.name != "Trabajo" else { return }
        store.renameLibrary(id: first.id, name: "Trabajo")
        store.createLibrary(named: "Personal")
        store.createLibrary(named: "Clientes")
        store.setActiveLibrary(id: first.id)

        var items: [(String, ClipContent, String?)] = [
            ("Mi portfolio", .text("https://www.behance.net/estudio"), nil),
            ("Gracias por escribir", .text("Gracias por escribir, te respondo en el día."), "#111111"),
            ("Pedido de presupuesto", .text("Hola, gracias por escribir. Para pasarte un presupuesto necesito saber qué piezas necesitás y para cuándo."), SlotsPalette.brandGradientAsset),
            ("Dirección estudio", .text("Echeverría 752, Buenos Aires"), "#E7DED2"),
            ("Link de la reunión", .text("https://meet.google.com/abc-defg-hij"), nil),
        ]
        if let image = saveImage(size: CGSize(width: 1920, height: 1080), name: "captura-story.png") {
            items.append(("Story Expo", image, nil))
        }
        items.append(("Naranja de marca", .text("#E2501D"), nil))
        items.append(("Contrato.pdf", .file(path: ClipContent.remoteOnlyPathPrefix + "Contrato.pdf", bookmark: nil), nil))

        let slots = store.slots(for: first.id)
        for (index, item) in items.enumerated() {
            let (title, content, background) = item
            if index < slots.count {
                store.updateSlot(id: slots[index].id) { record in
                    record.setContent(content)
                    record.title = title
                    record.cardBackgroundHex = background
                }
            } else if let order = store.addSlot(toLibraryId: first.id, content: content, title: title), let background {
                store.updateActiveSlot(order: order) { $0.cardBackgroundHex = background }
            }
        }

        ClipboardHistory.debugReplace(with: [
            ClipboardEntry(kind: .text, text: "https://www.figma.com/file/abc123/portfolio-2026"),
            ClipboardEntry(kind: .text, text: "Reunión del jueves a las 15:00 en la oficina de Palermo. Llevar la propuesta impresa.", createdAt: Date().addingTimeInterval(-1_800)),
            ClipboardEntry(kind: .text, text: "+54 11 5555-0123", createdAt: Date().addingTimeInterval(-7_200)),
            ClipboardEntry(kind: .text, text: "Alias para la transferencia: estudio.pagos", createdAt: Date().addingTimeInterval(-26_000)),
            ClipboardEntry(kind: .text, text: "https://meet.google.com/abc-defg-hij", createdAt: Date().addingTimeInterval(-90_000)),
        ])
    }

    private static func saveImage(size: CGSize, name: String) -> ClipContent? {
        guard let source = UIImage(named: "DegradeNaranja") else { return nil }
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let data = UIGraphicsImageRenderer(size: size, format: format).pngData { _ in
            source.draw(in: CGRect(origin: .zero, size: size))
        }
        let url = AppSupportDirectory.images.appendingPathComponent(name)
        guard (try? data.write(to: url, options: .atomic)) != nil else { return nil }
        return .image(fileName: name)
    }
}
#endif
