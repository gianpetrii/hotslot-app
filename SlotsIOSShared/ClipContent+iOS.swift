import SwiftUI

/// Lo que el iPhone necesita del contenido de un slot y que el Mac no usa.
extension ClipContent {
    var imageURL: URL? {
        guard case .image(let fileName) = self else { return nil }
        return AppSupportDirectory.images.appendingPathComponent(fileName)
    }

    var isText: Bool {
        if case .text = self { return true }
        return false
    }
}

extension SlotsColor {
    /// Colores que usa el iPhone y que el tema compartido ya no trae.
    static let linea = Color.slotsDynamic(light: 0xE6E3DF, dark: 0xFFFFFF, darkOpacity: 0.12)
    static let textoSobreOscuro = Color.slotsDynamic(light: 0xB9B4AE, dark: 0x5E5A56)
}
