import KeyboardShortcuts
import SwiftUI

/// Elementos del panel de muestra que el recorrido puede resaltar.
enum TutorialTarget: Hashable {
    case title, grid, slot1, slot2, history, search, pills, saveButton, settingsButton
    /// El notch (o el centro de la barra de menú): está fuera del panel, se ubica con la pantalla.
    case notch
}

/// Recortes de texto: palabras sueltas o teclas (cada carácter va en su propia tecla).
enum TutorialToken {
    case text(String)
    case keys(String)
}

enum TutorialBalloonSide {
    case right, left, above, below
}

struct TutorialStep {
    let target: TutorialTarget
    let side: TutorialBalloonSide
    let title: String
    let text: [TutorialToken]
    /// Radio del hueco: 28 en grilla, slots e historial; 32 en pills, botones y buscador.
    let holeRadius: CGFloat
    var showsContextMenu = false
}

enum TutorialPhase: Hashable {
    case welcome
    case popup
    case step(Int)
    case closing
    /// Después del recorrido: pasos de configuración, solo si hacen falta.
    case permission
    case privacy
}

/// Estado del tutorial de primera vez. Todo vive acá, en memoria: nunca toca los slots ni el historial del usuario.
@Observable
@MainActor
final class TutorialModel {
    var phase: TutorialPhase = .welcome

    /// Cierra el tutorial del todo (después del último paso que corresponda).
    var onClose: (() -> Void)?

    /// Accesibilidad: hace falta para pegar en otras apps. Se pide una sola vez.
    var permissionGranted = AccessibilityPermission.isTrusted
    private let needsPermission = !AccessibilityPermission.isTrusted
    /// Uso anónimo (opt-in): se pregunta una sola vez, apagado por defecto.
    private let needsPrivacy = Telemetry.isConfigured && !AppSettings.load().hasAnsweredAnalyticsPrompt
    var shareUsage = false
    /// La vista lo completa: dispara el pedido del sistema (así Enter hace lo mismo que el botón).
    var requestPermission: (() -> Void)?

    let steps: [TutorialStep]

    init() {
        let save1 = Self.keys(for: .copyToSlotName(1), fallback: "⌘⌃A")
        let paste1 = Self.keys(for: .pasteSlotName(1), fallback: "⌘⇧A")
        steps = [
            TutorialStep(
                target: .grid, side: .right, title: tr("Tus slots"),
                text: [.text(tr("Cada slot guarda algo que mandás seguido: un link, un texto, una imagen. Hacé clic en un slot lleno y se pega en la app donde estabas."))],
                holeRadius: 28
            ),
            TutorialStep(
                target: .slot1, side: .right, title: tr("Guardá y pegá con atajos"),
                text: [
                    .text(tr("Seleccioná algo y apretá ")), .keys(save1),
                    .text(tr(" para guardarlo en el slot 1. Con ")), .keys(paste1),
                    .text(tr(" lo pegás donde estés. A · S · D · Q · W son los slots 1 a 5. Son los atajos de fábrica: hacé clic en el atajo de cualquier slot para cambiarlo.")),
                ],
                holeRadius: 28
            ),
            TutorialStep(
                target: .history, side: .left, title: tr("Lo último que copiaste"),
                text: [.text(tr("El historial guarda lo que vas copiando. Arrastrá un ítem a un slot y queda guardado."))],
                holeRadius: 28
            ),
            TutorialStep(
                target: .slot2, side: .below, title: tr("Cambiá nombre y orden"),
                text: [.text(tr("Clic derecho en un slot para renombrarlo, cambiarle el color, reemplazar lo que tiene, moverlo a otra biblioteca o vaciarlo. Arrastralo para cambiarlo de lugar."))],
                holeRadius: 28, showsContextMenu: true
            ),
            TutorialStep(
                target: .search, side: .below, title: tr("Encontrá todo"),
                text: [
                    .text(tr("Buscá en tus slots y en el historial con ")), .keys("⌘F"),
                    .text(tr(", o empezá a escribir con el panel abierto.")),
                ],
                holeRadius: 32
            ),
            TutorialStep(
                target: .pills, side: .above, title: tr("Ordená por tema"),
                text: [.text(tr("Cambiá de biblioteca tocando su nombre. Con el + creás una nueva y le ponés el nombre que quieras."))],
                holeRadius: 32
            ),
            TutorialStep(
                target: .saveButton, side: .above, title: tr("Más slots"),
                text: [.text(tr("Guardá lo que tenés copiado en un slot nuevo. ¿Necesitás más de 5? Scrolleá la grilla y tocá «Nuevo slot»."))],
                holeRadius: 32
            ),
            TutorialStep(
                target: .notch, side: .below, title: tr("La barra del notch"),
                text: [.text(tr("Pasá el mouse por el notch (o por el centro de la barra de menú) y, después de un instante, baja una barra con tus slots y bibliotecas. Un clic en un slot lo copia, sin abrir el panel. Se puede apagar o ajustar desde Ajustes."))],
                holeRadius: 20
            ),
            TutorialStep(
                target: .settingsButton, side: .below, title: tr("Tus ajustes"),
                text: [.text(tr("Cambiá tus atajos, incluido el que abre el panel, revisá los permisos y volvé a ver este recorrido cuando quieras."))],
                holeRadius: 32
            ),
        ]
    }

    var togglePanelKeys: String { Self.keys(for: .togglePanel, fallback: "⌘⇧V") }

    var stepCount: Int { steps.count }

    /// Los atajos que se muestran son los que la persona tiene configurados.
    private static func keys(for name: KeyboardShortcuts.Name, fallback: String) -> String {
        guard let description = KeyboardShortcuts.Shortcut(name: name)?.description else { return fallback }
        // Como en el diseño de Dante: ⌘ primero, después el resto de las teclas.
        return description.contains("⌘") ? "⌘" + description.replacingOccurrences(of: "⌘", with: "") : description
    }

    // MARK: - Navegación

    func startTour() {
        phase = .step(0)
    }

    func next() {
        switch phase {
        case .popup: startTour()
        case .step(let index): phase = index + 1 < steps.count ? .step(index + 1) : .closing
        default: break
        }
    }

    /// Termina el recorrido (al final, al saltear o con «Manos a la obra»): sigue con la configuración que falte.
    func close() {
        switch phase {
        case .permission:
            if needsPrivacy { phase = .privacy } else { finish() }
        case .privacy:
            finish()
        default:
            if needsPermission { phase = .permission }
            else if needsPrivacy { phase = .privacy }
            else { finish() }
        }
    }

    func finish() {
        if needsPrivacy, phase == .privacy {
            var settings = AppSettings.load()
            settings.analyticsEnabled = shareUsage
            settings.hasAnsweredAnalyticsPrompt = true
            settings.save()
            Telemetry.consentChanged()
        }
        onClose?()
    }

    func back() {
        if case .step(let index) = phase, index > 0 { phase = .step(index - 1) }
    }
}
