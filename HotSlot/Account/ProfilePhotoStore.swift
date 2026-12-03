import AppKit

/// Foto de perfil: se guarda solo en esta Mac (Application Support), nunca se sube a la nube.
@MainActor @Observable
final class ProfilePhotoStore {
    static let shared = ProfilePhotoStore()

    private(set) var image: NSImage?
    private var uid: String?

    private func url(for uid: String) -> URL {
        let folder = AppSupportDirectory.root.appendingPathComponent("Profile", isDirectory: true)
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        return folder.appendingPathComponent("photo-\(uid).jpg")
    }

    /// Carga la foto de la cuenta activa (o ninguna al cerrar sesión).
    func load(for uid: String?) {
        self.uid = uid
        image = uid.flatMap { NSImage(contentsOf: url(for: $0)) }
    }

    func set(from source: URL) {
        guard let uid, let original = NSImage(contentsOf: source) else { return }
        let side: CGFloat = 256
        let size = original.size
        let crop = min(size.width, size.height)
        let target = NSImage(size: NSSize(width: side, height: side))
        target.lockFocus()
        original.draw(
            in: NSRect(x: 0, y: 0, width: side, height: side),
            from: NSRect(x: (size.width - crop) / 2, y: (size.height - crop) / 2, width: crop, height: crop),
            operation: .copy, fraction: 1
        )
        target.unlockFocus()
        guard let tiff = target.tiffRepresentation,
              let rep = NSBitmapImageRep(data: tiff),
              let jpeg = rep.representation(using: .jpeg, properties: [.compressionFactor: 0.85]) else { return }
        try? jpeg.write(to: url(for: uid), options: .atomic)
        image = target
    }

    func remove() {
        guard let uid else { return }
        try? FileManager.default.removeItem(at: url(for: uid))
        image = nil
    }

    /// Al borrar la cuenta se borra también la foto local.
    func delete(for uid: String) {
        try? FileManager.default.removeItem(at: url(for: uid))
        if self.uid == uid { image = nil }
    }
}
