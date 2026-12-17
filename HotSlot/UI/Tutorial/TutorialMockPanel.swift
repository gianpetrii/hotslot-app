import SwiftUI

// MARK: - Medición de elementos

struct TutorialFramesKey: PreferenceKey {
    static var defaultValue: [TutorialTarget: Anchor<CGRect>] = [:]

    static func reduce(value: inout [TutorialTarget: Anchor<CGRect>], nextValue: () -> [TutorialTarget: Anchor<CGRect>]) {
        value.merge(nextValue()) { $1 }
    }
}

extension View {
    func tutorialTarget(_ target: TutorialTarget) -> some View {
        anchorPreference(key: TutorialFramesKey.self, value: .bounds) { [target: $0] }
    }
}

// MARK: - Logo

/// Marca de Slots: un rectángulo alto y dos cuadrados, el de abajo naranja.
struct SlotsLogoMark: View {
    var height: CGFloat = 120

    var body: some View {
        let stroke = height * 0.055
        ZStack(alignment: .topLeading) {
            RoundedRectangle(cornerRadius: height * 0.1, style: .continuous)
                .strokeBorder(SlotsColor.tinta, lineWidth: stroke)
                .frame(width: height * 0.43, height: height)
            RoundedRectangle(cornerRadius: height * 0.1, style: .continuous)
                .strokeBorder(SlotsColor.tinta, lineWidth: stroke)
                .frame(width: height * 0.5, height: height * 0.44)
                .offset(x: height * 0.5)
            RoundedRectangle(cornerRadius: height * 0.09, style: .continuous)
                .fill(SlotsColor.naranja)
                .frame(width: height * 0.44, height: height * 0.43)
                .offset(x: height * 0.53, y: height * 0.55)
        }
        .frame(width: height * 1.0, height: height, alignment: .topLeading)
    }
}

// MARK: - Texto con teclas

/// Tecla dentro del texto: 26 de alto, fondo #F1EDE8.
struct TutorialKeyCap: View {
    let symbol: String

    var body: some View {
        Text(symbol)
            .font(SettingsStyle.medium(13))
            .foregroundStyle(SlotsColor.textoPrincipal)
            .padding(.horizontal, 7)
            .frame(minWidth: 26, minHeight: 26)
            .background(
                RoundedRectangle(cornerRadius: 7, style: .continuous)
                    .fill(SlotsColor.teclaFondo)
                    .shadow(color: SlotsColor.tinta.opacity(0.12), radius: 0, y: 1.5)
            )
    }
}

/// Párrafo que mezcla palabras y teclas, con salto de línea automático.
struct TutorialRichText: View {
    let tokens: [TutorialToken]
    var fontSize: CGFloat = 14

    var body: some View {
        TutorialWrapLayout(spacing: 4, lineSpacing: 2) {
            ForEach(Array(items.enumerated()), id: \.offset) { _, item in
                switch item {
                case .word(let word):
                    Text(word)
                        .font(SettingsStyle.regular(fontSize))
                        .foregroundStyle(SlotsColor.textoTerciario)
                        .frame(minHeight: 26)
                case .keys(let symbols):
                    HStack(spacing: 3) {
                        ForEach(Array(symbols.enumerated()), id: \.offset) { _, symbol in
                            TutorialKeyCap(symbol: symbol)
                        }
                    }
                }
            }
        }
    }

    private enum Item {
        case word(String)
        case keys([String])
    }

    private var items: [Item] {
        var result: [Item] = []
        for token in tokens {
            switch token {
            case .text(let text):
                let words = text.split(separator: " ", omittingEmptySubsequences: true).map(String.init)
                // El punto o la coma que sigue a una tecla se pega a la palabra anterior.
                result.append(contentsOf: words.map { Item.word($0) })
            case .keys(let keys):
                result.append(.keys(keys.map { String($0) }))
            }
        }
        return result
    }
}

struct TutorialWrapLayout: Layout {
    var spacing: CGFloat = 4
    var lineSpacing: CGFloat = 4

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        var x: CGFloat = 0, y: CGFloat = 0, lineHeight: CGFloat = 0, widest: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > 0, x + size.width > maxWidth {
                widest = max(widest, x - spacing)
                x = 0
                y += lineHeight + lineSpacing
                lineHeight = 0
            }
            x += size.width + spacing
            lineHeight = max(lineHeight, size.height)
        }
        widest = max(widest, x - spacing)
        return CGSize(width: proposal.width ?? widest, height: y + lineHeight)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX, y = bounds.minY, lineHeight: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > bounds.minX, x + size.width > bounds.maxX {
                x = bounds.minX
                y += lineHeight + lineSpacing
                lineHeight = 0
            }
            view.place(at: CGPoint(x: x, y: y + (lineHeight == 0 ? 0 : 0)), proposal: ProposedViewSize(size))
            x += size.width + spacing
            lineHeight = max(lineHeight, size.height)
        }
    }
}

// MARK: - Datos de muestra (solo en memoria)

struct SampleSlot {
    enum Look { case flyer, paper, dark }
    let index: Int
    let kind: String
    let title: String
    let look: Look
    let shortcut: String
}

let sampleSlots: [Int: SampleSlot] = [
    1: SampleSlot(index: 1, kind: tr("Imagen"), title: tr("Flyer\nExpo"), look: .flyer, shortcut: "⌘⇧A"),
    2: SampleSlot(index: 2, kind: "meet.google.com", title: tr("Link de la reunión"), look: .paper, shortcut: "⌘⇧S"),
    3: SampleSlot(index: 3, kind: tr("Texto"), title: tr("Respuesta presupuesto"), look: .paper, shortcut: "⌘⇧D"),
    4: SampleSlot(index: 4, kind: "Color", title: "#E2501D", look: .dark, shortcut: "⌘⇧Q"),
    5: SampleSlot(index: 5, kind: tr("Texto"), title: tr("Gracias por escribir"), look: .paper, shortcut: "⌘⇧W"),
]

private struct SampleHistoryRow: Identifiable {
    let id = UUID()
    let title: String
    let detail: String
}

private let sampleHistory: [SampleHistoryRow] = [
    SampleHistoryRow(title: "meet.google.com/abc-defg-hij", detail: tr("Link · hace 2 min")),
    SampleHistoryRow(title: tr("Hola Lucía, te paso el presupuesto con los cambios que hablamos."), detail: tr("Texto · hace 9 min")),
    SampleHistoryRow(title: "#E2501D", detail: tr("Color · hace 21 min")),
    SampleHistoryRow(title: tr("Gracias por escribir, te respondo en el día."), detail: tr("Texto · hace 1 h")),
    SampleHistoryRow(title: "flyer-expo-2026.png", detail: tr("Imagen · hace 3 h")),
    SampleHistoryRow(title: "Av. Santa Fe 3253, Palermo", detail: tr("Texto · ayer")),
]

// MARK: - Panel de muestra

/// Réplica estática del panel con slots de ejemplo. No lee ni escribe nada del usuario.
struct TutorialMockPanel: View {
    var body: some View {
        PanelChrome {
            VStack(spacing: HotSlotDesign.panelSectionGap) {
                header
                HStack(alignment: .top, spacing: HotSlotDesign.panelBodyGap) {
                    grid
                        .padding(.top, HotSlotDesign.panelColumnTopInset)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                    history
                        .padding(.top, HotSlotDesign.panelColumnTopInset)
                        .frame(width: HotSlotDesign.historyColumnWidth)
                }
                .padding(.horizontal, HotSlotDesign.horizontalPadding)
                .frame(maxHeight: .infinity)
                libraryBar
            }
            .padding(.bottom, SlotsSpace.xl)
            .frame(width: HotSlotDesign.panelWidth, height: HotSlotDesign.panelHeight, alignment: .top)
        }
    }

    // MARK: Cabecera

    private var header: some View {
        HStack(alignment: .center, spacing: SlotsSpace.l) {
            Text("Trabajo")
                .font(SlotsFont.tituloPantalla(false))
                .foregroundStyle(SlotsColor.textoPrincipal)
                .lineLimit(1)
                .tutorialTarget(.title)
                .frame(maxWidth: .infinity, minHeight: SlotsRadius.controlAlto, alignment: .leading)

            HStack(spacing: SlotsSpace.s) {
                searchField.tutorialTarget(.search)
                circleButton("slider.horizontal.3", iconSize: 18).tutorialTarget(.settingsButton)
                circleButton("xmark", iconSize: 14)
            }
        }
        .padding(.horizontal, HotSlotDesign.horizontalPadding)
        .padding(.top, SlotsSpace.xl)
    }

    private var searchField: some View {
        HStack(spacing: SlotsSpace.s) {
            ZStack {
                Circle().fill(SlotsColor.superficieAlta).frame(width: 32, height: 32)
                Image(systemName: "magnifyingglass")
                    .font(.system(size: 14, weight: .medium))
                    .foregroundStyle(SlotsColor.textoPrincipal)
            }
            Text(tr("Buscar en slots e historial"))
                .font(SlotsFont.textoUI)
                .foregroundStyle(SlotsColor.textoSecundario)
            Spacer(minLength: 0)
            Text("⌘F")
                .font(SlotsFont.etiqueta)
                .foregroundStyle(SlotsColor.textoSecundario)
                .padding(.horizontal, SlotsSpace.s)
                .padding(.vertical, SlotsSpace.xs)
                .background(Capsule(style: .continuous).fill(SlotsColor.chip))
        }
        .padding(.horizontal, SlotsSpace.s)
        .frame(width: HotSlotDesign.panelSearchFieldWidth, height: SlotsRadius.controlAlto)
        .background(
            Capsule(style: .continuous)
                .fill(SlotsColor.superficieAlta)
                .overlay(Capsule(style: .continuous).strokeBorder(SlotsColor.separador, lineWidth: 1))
        )
    }

    private func circleButton(_ symbol: String, iconSize: CGFloat) -> some View {
        Image(systemName: symbol)
            .font(.system(size: iconSize, weight: .medium))
            .foregroundStyle(SlotsColor.textoPrincipal)
            .frame(width: SlotsRadius.controlAlto, height: SlotsRadius.controlAlto)
            .background(Circle().fill(SlotsColor.chip))
    }

    // MARK: Grilla

    private var grid: some View {
        GeometryReader { geo in
            let gap = SlotsSpace.entreCards
            let columnWidth = (geo.size.width - gap * 2) / 3
            let rowHeight = (geo.size.height - gap) / 2
            HStack(spacing: gap) {
                card(1).frame(width: columnWidth, height: rowHeight * 2 + gap).tutorialTarget(.slot1)
                VStack(spacing: gap) {
                    HStack(spacing: gap) {
                        card(2).frame(width: columnWidth, height: rowHeight).tutorialTarget(.slot2)
                        card(3).frame(width: columnWidth, height: rowHeight)
                    }
                    HStack(spacing: gap) {
                        card(4).frame(width: columnWidth, height: rowHeight)
                        card(5).frame(width: columnWidth, height: rowHeight)
                    }
                }
            }
        }
        .tutorialTarget(.grid)
    }

    private func card(_ index: Int) -> some View {
        MockSlotCard(slot: sampleSlots[index]!)
    }

    // MARK: Historial

    private var history: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.s) {
            HStack {
                Text(tr("Historial"))
                    .font(SlotsFont.tituloHistorial)
                    .foregroundStyle(SlotsColor.textoPrincipal)
                Spacer()
                Text(tr("Arrastrá a un slot"))
                    .font(SlotsFont.etiqueta)
                    .foregroundStyle(SlotsColor.textoSecundario)
            }
            .padding(.bottom, 4)
            ForEach(sampleHistory) { row in
                VStack(alignment: .leading, spacing: 2) {
                    Text(row.title)
                        .font(SettingsStyle.medium(14))
                        .foregroundStyle(SlotsColor.textoPrincipal)
                        .lineLimit(2)
                    Text(row.detail)
                        .font(SettingsStyle.regular(12))
                        .foregroundStyle(SlotsColor.textoSecundario)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(RoundedRectangle(cornerRadius: HotSlotDesign.cardCornerRadius, style: .continuous).fill(SlotsColor.filaReposo))
            }
            Spacer(minLength: 0)
        }
        .tutorialTarget(.history)
    }

    // MARK: Bibliotecas

    private var libraryBar: some View {
        HStack(spacing: SlotsSpace.m) {
            HStack(spacing: SlotsSpace.s) {
                LibraryPillLabel(name: "Trabajo", count: 5, isActive: true)
                LibraryPillLabel(name: tr("Música"), count: 4, isActive: false)
                LibraryPillLabel(name: "Personal", count: 3, isActive: false)
                Image(systemName: "plus")
                    .font(.system(size: 16, weight: .medium))
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .frame(width: SlotsRadius.controlAlto, height: SlotsRadius.controlAlto)
                    .background(Circle().fill(SlotsColor.superficieAlta))
            }
            .tutorialTarget(.pills)
            Spacer(minLength: 0)
            HStack(spacing: 0) {
                Text(tr("Guardar portapapeles"))
                    .font(SlotsFont.textoUI)
                    .foregroundStyle(.white)
                    .padding(.leading, 20)
                    .padding(.trailing, 14)
                Text("›")
                    .font(.system(size: 18, weight: .medium))
                    .foregroundStyle(.white)
                    .frame(width: 36, height: 36)
                    .background(Circle().fill(Color.white.opacity(0.12)))
                    .padding(.trailing, 6)
            }
            .frame(height: SlotsRadius.controlAlto)
            .background(Capsule(style: .continuous).fill(SlotsColor.cardOscura))
            .tutorialTarget(.saveButton)
        }
        .padding(.horizontal, HotSlotDesign.horizontalPadding)
    }

}

/// Muestra del menú de clic derecho: es el menú real, dibujado a mano.
struct TutorialContextMenu: View {
    private let items: [(String, Bool)] = [
        (tr("Renombrar…"), false),
        (tr("Color de fondo"), true),
        (tr("Reemplazar con el portapapeles"), false),
        (tr("Mover a…"), true),
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(Array(items.enumerated()), id: \.offset) { index, item in
                HStack {
                    Text(item.0)
                    Spacer(minLength: 8)
                    if item.1 { Image(systemName: "chevron.right").font(.system(size: 10, weight: .semibold)) }
                }
                .font(SettingsStyle.regular(13))
                .foregroundStyle(index == 0 ? Color.white : SlotsColor.textoPrincipal)
                .padding(.horizontal, 10)
                .frame(height: 28)
                .background(RoundedRectangle(cornerRadius: 7, style: .continuous).fill(index == 0 ? SlotsColor.naranja : Color.clear))
            }
            Rectangle().fill(SlotsColor.separador).frame(height: 1).padding(.vertical, 4)
            HStack {
                Text(tr("Vaciar slot"))
                Spacer()
            }
            .font(SettingsStyle.regular(13))
            .foregroundStyle(SlotsColor.textoPrincipal)
            .padding(.horizontal, 10)
            .frame(height: 28)
        }
        .padding(6)
        .frame(width: 236)
        .background(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(Color.slotsDynamic(light: 0xFAF8F5, lightOpacity: 0.96, dark: 0x1E1C1A, darkOpacity: 0.96))
                .shadow(color: Color(slotsHex: 0x28190A, opacity: 0.26), radius: 18, y: 14)
                .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).strokeBorder(SlotsColor.separador, lineWidth: 0.5))
        )
    }
}

// MARK: - Card de muestra

struct MockSlotCard: View {
    let slot: SampleSlot

    var body: some View {
        ZStack(alignment: .topLeading) {
            background
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text("Slot \(slot.index)")
                        Text(slot.kind)
                    }
                    .font(SlotsFont.etiqueta)
                    .foregroundStyle(secondary)
                    Spacer(minLength: 8)
                    Text(slot.shortcut)
                        .font(SettingsStyle.medium(11))
                        .foregroundStyle(slot.look == .paper ? SlotsColor.textoSecundario : SlotsColor.chipTintaSobreColor)
                        .padding(.horizontal, 8)
                        .frame(height: HotSlotDesign.slotHeaderChipHeight)
                        .background(Capsule(style: .continuous).fill(slot.look == .paper ? SlotsColor.teclaFondo : SlotsColor.chipSobreColor))
                }
                if slot.look == .flyer {
                    VStack(alignment: .leading, spacing: 4) {
                        Spacer(minLength: 0)
                        Text(tr("EXPO DISEÑO 26")).font(SettingsStyle.medium(12)).foregroundStyle(.white.opacity(0.85))
                        Text(tr("14—16\nNOV")).font(SettingsStyle.medium(34)).tracking(-1.2).foregroundStyle(.white)
                        Text(tr("PALERMO, CABA\n18 A 22 H\nENTRADA LIBRE")).font(SettingsStyle.regular(11)).foregroundStyle(.white.opacity(0.85))
                        Spacer(minLength: 0)
                    }
                    .padding(.top, 8)
                }
                Spacer(minLength: 0)
                HStack(alignment: .bottom) {
                    Text(slot.title)
                        .font(SlotsFont.tituloCard)
                        .tracking(-0.9)
                        .foregroundStyle(primary)
                        .lineLimit(3)
                        .minimumScaleFactor(0.7)
                        .multilineTextAlignment(.leading)
                    Spacer(minLength: 0)
                    if slot.look == .dark {
                        Circle().fill(SlotsColor.naranja).frame(width: 34, height: 34)
                    }
                }
            }
            .padding(SlotsSpace.m)
        }
        .clipShape(RoundedRectangle(cornerRadius: HotSlotDesign.cardCornerRadius, style: .continuous))
    }

    private var primary: Color { slot.look == .paper ? SlotsColor.textoPrincipal : .white }
    private var secondary: Color { slot.look == .paper ? SlotsColor.textoSecundario : .white.opacity(0.85) }

    @ViewBuilder private var background: some View {
        switch slot.look {
        case .paper:
            SlotsColor.piedra
        case .dark:
            SlotsColor.cardOscura
        case .flyer:
            LinearGradient(
                stops: [
                    .init(color: Color(slotsHex: 0xF4ECE4), location: 0),
                    .init(color: Color(slotsHex: 0xE9915A), location: 0.38),
                    .init(color: Color(slotsHex: 0xB5461F), location: 0.68),
                    .init(color: Color(slotsHex: 0x2A1414), location: 1),
                ],
                startPoint: .top, endPoint: .bottom
            )
        }
    }
}


// MARK: - Barra del notch de muestra

/// La barra del notch como en la app: resplandor, y después baja con cuatro slots y las bibliotecas.
struct TutorialNotchDemo: View {
    let neckWidth: CGFloat
    let neckHeight: CGFloat
    let dropped: Bool

    static func size(neckHeight: CGFloat) -> CGSize {
        CGSize(width: NotchShelfMetrics.contentWidth, height: NotchShelfMetrics.contentHeight + neckHeight)
    }

    var body: some View {
        let size = Self.size(neckHeight: neckHeight)
        let shape = NotchGlassShape(neckWidth: neckWidth, neckHeight: neckHeight)
        ZStack(alignment: .top) {
            // Resplandor alrededor del notch mientras «espera».
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(SlotsColor.naranja.opacity(0.9), lineWidth: 10)
                .blur(radius: 9)
                .frame(width: neckWidth + 6, height: neckHeight + 3)
                .frame(width: size.width, height: size.height, alignment: .top)
                .opacity(dropped ? 0 : 1)

            ZStack(alignment: .top) {
                shape.fill(Color.slotsDynamic(light: 0xF6F3EF, lightOpacity: 0.94, dark: 0x262422, darkOpacity: 0.94))
                VStack(alignment: .leading, spacing: NotchShelfMetrics.sectionGap) {
                    HStack(spacing: NotchShelfMetrics.gap) {
                        ForEach([3, 2, 4, 5], id: \.self) { index in
                            MockSlotCard(slot: sampleSlots[index]!)
                                .frame(width: NotchShelfMetrics.tileWidth, height: NotchShelfMetrics.tileHeight)
                        }
                        RoundedRectangle(cornerRadius: NotchShelfMetrics.tileCorner, style: .continuous)
                            .strokeBorder(SlotsColor.bordeDiscontinuo, style: StrokeStyle(lineWidth: 1.5, dash: [5, 4]))
                            .overlay(Image(systemName: "plus").font(.system(size: 18, weight: .medium)).foregroundStyle(SlotsColor.textoSecundario))
                            .frame(width: NotchShelfMetrics.tileWidth, height: NotchShelfMetrics.tileHeight)
                    }
                    HStack(spacing: SlotsSpace.s) {
                        ForEach([tr("Trabajo"), tr("Personal"), tr("Ideas")].indices, id: \.self) { i in
                            Text([tr("Trabajo"), tr("Personal"), tr("Ideas")][i])
                                .font(SettingsStyle.medium(13))
                                .foregroundStyle(i == 0 ? SlotsColor.accionTexto : SlotsColor.textoPrincipal)
                                .padding(.horizontal, 14)
                                .frame(height: SlotsRadius.controlAlto)
                                .background(Capsule(style: .continuous).fill(i == 0 ? SlotsColor.accionFondo : SlotsColor.superficieAlta))
                        }
                    }
                }
                .padding(.top, neckHeight + NotchShelfMetrics.padVertical)
                .frame(width: size.width - NotchShelfMetrics.pad * 2, height: size.height, alignment: .top)
            }
            .frame(width: size.width, height: size.height)
            .clipShape(shape)
            .shadow(color: Color(slotsHex: 0x462D14, opacity: 0.30), radius: 18, y: 8)
            .offset(y: dropped ? 0 : -(size.height + 40))
            .opacity(dropped ? 1 : 0)
        }
        .frame(width: size.width, height: size.height, alignment: .top)
        .allowsHitTesting(false)
    }
}
