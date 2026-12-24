import XCTest
@testable import HotSlot

/// Regla compartida con iOS: título vacío + contenido = sin nombre a propósito.
final class UnnamedSlotTests: XCTestCase {
    private func slot(_ label: String, _ content: ClipContent?, index: Int = 3) -> Slot {
        Slot(index: index, label: label, content: content, cardBackgroundHex: nil)
    }

    func testSlotConContenidoYSinNombreNoMuestraTitulo() {
        let s = slot("", .text("Hola, este es un texto"))
        XCTAssertTrue(SlotCardCopy.isUnnamedOnPurpose(s))
        XCTAssertEqual(SlotCardCopy.visibleCardTitle(for: s), "")
        XCTAssertEqual(SlotCardCopy.editingTitle(for: s), "")
        XCTAssertEqual(SlotCardCopy.spokenTitle(for: s), "Hola, este es un texto")
        XCTAssertEqual(SlotCardCopy.displayTitle(for: s), "Hola, este es un texto")
    }

    func testSlotVacioSinNombreMuestraElDeArranque() {
        let s = slot("", nil)
        XCTAssertFalse(SlotCardCopy.isUnnamedOnPurpose(s))
        XCTAssertEqual(SlotCardCopy.visibleCardTitle(for: s), "Slot 3")
    }

    func testSlotConNombreDeArranqueSigueMostrandoTitulo() {
        let s = slot("Slot 3", .text("x"))
        XCTAssertFalse(SlotCardCopy.isUnnamedOnPurpose(s))
        XCTAssertEqual(SlotCardCopy.visibleCardTitle(for: s), "Slot 3")
    }

    func testGuardarSinNombreDejaElTextoSinTituloYNombraElResto() {
        XCTAssertEqual(SlotRecord.automaticTitle(for: .text("Hola mundo")), "")
        XCTAssertEqual(SlotRecord.automaticTitle(for: .text("https://www.getslots.app/x")), "getslots.app")
        XCTAssertEqual(SlotRecord.automaticTitle(for: .text("e2470f")), "#E2470F")
    }
}
