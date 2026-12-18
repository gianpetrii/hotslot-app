import SwiftUI

/// Historial de lo que copiaste en este iPhone. Es independiente del historial del Mac.
struct HistorySheet: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.scenePhase) private var scenePhase

    @State private var entries: [ClipboardEntry] = []
    @State private var copiedId: UUID?
    @State private var notice: String?
    @State private var slotRequest: NewSlotSheet.Request?
    @State private var confirmClear = false
    @State private var showGuide = false

    var body: some View {
        VStack(spacing: SlotsSpace.m) {
            SheetHeader(title: "Historial") { dismiss() }

            if entries.isEmpty {
                emptyState
            } else {
                ScrollView {
                    LazyVStack(spacing: SlotsSpace.s) {
                        ForEach(entries) { entry in row(entry) }
                    }
                }
                .scrollIndicators(.hidden)
            }

            if let notice {
                Text(notice)
                    .slotsText(13, medium: false)
                    .foregroundStyle(SlotsColor.textoSecundario)
                    .frame(maxWidth: .infinity)
                    .transition(.opacity)
            }

            VStack(spacing: SlotsSpace.s) {
                SheetPrimaryButton(title: "Guardar lo que tengo copiado") { saveNow() }
                if !entries.isEmpty {
                    Button { confirmClear = true } label: {
                        Text("Vaciar historial")
                            .slotsText(15)
                            .foregroundStyle(SlotsColor.rosadoTexto)
                            .frame(maxWidth: .infinity)
                            .frame(height: 44)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding(.horizontal, SlotsSpace.m)
        .padding(.top, 28)
        .padding(.bottom, SlotsSpace.s)
        .onAppear(perform: reload)
        .onChange(of: scenePhase) { _, phase in if phase == .active { reload() } }
        .sheet(item: $slotRequest) { request in
            NewSlotSheet(request: request) { _, _ in dismiss() }
        }
        .sheet(isPresented: $confirmClear) {
            ConfirmDeleteSheet(
                title: "¿Vaciar el historial?",
                message: "Se borran todos los ítems guardados en este iPhone. No afecta a tus slots ni al historial del Mac.",
                confirmTitle: "Vaciar historial"
            ) {
                ClipboardHistory.clear()
                reload()
            }
        }
        .sheet(isPresented: $showGuide) { SettingsSheet() }
        .slotsSheetStyle(detents: [.large])
    }

    // MARK: - Piezas

    private var emptyState: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            Spacer(minLength: 0)
            Text("Todavía no guardaste nada")
                .slotsText(28, tracking: -0.03, lineHeight: 1.05)
                .foregroundStyle(SlotsColor.textoPrincipal)
            Text("iOS no deja a una app mirar el portapapeles en segundo plano. Armá un atajo con «Obtener portapapeles» y «Guardar en el historial», y asignalo a Tocar atrás, al Botón de Acción o al Centro de Control. Así guardás lo que copiás sin abrir Slots.")
                .slotsText(15, medium: false, lineHeight: 1.4)
                .foregroundStyle(SlotsColor.textoTerciario)
            Button { UIApplication.shared.open(HistoryShortcut.url) } label: {
                Text("Agregar el atajo")
                    .slotsText(15)
                    .foregroundStyle(SlotsColor.accionTexto)
                    .padding(.horizontal, 18)
                    .frame(height: 44)
                    .background(SlotsColor.accionFondo, in: Capsule())
            }
            .buttonStyle(.plain)
            Button { showGuide = true } label: {
                Text("Ver cómo configurarlo")
                    .slotsText(15)
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .padding(.horizontal, 18)
                    .frame(height: 44)
                    .background(SlotsColor.tarjeta, in: Capsule())
            }
            .buttonStyle(.plain)
            Spacer(minLength: 0)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func row(_ entry: ClipboardEntry) -> some View {
        let isCopied = copiedId == entry.id
        return Button { copy(entry) } label: {
            HStack(spacing: 12) {
                content(of: entry)
                Spacer(minLength: 0)
                if isCopied {
                    Image(systemName: "checkmark")
                        .font(.system(size: 11, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(width: 24, height: 24)
                        .background(SlotsColor.naranja, in: Circle())
                } else {
                    Text(entry.createdAt.formatted(.relative(presentation: .named)))
                        .slotsText(12, medium: false)
                        .foregroundStyle(SlotsColor.textoSecundario)
                }
            }
            .padding(SlotsSpace.m)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        }
        .buttonStyle(.plain)
        .contextMenu {
            Button("Guardar como slot", systemImage: "square.grid.2x2") { saveAsSlot(entry) }
            Button("Eliminar", systemImage: "trash", role: .destructive) {
                withAnimation(.easeOut(duration: 0.2)) {
                    ClipboardHistory.delete(id: entry.id)
                    reload()
                }
            }
        }
        .accessibilityAction(named: "Guardar como slot") { saveAsSlot(entry) }
        .accessibilityLabel(entry.kind == .image ? "Imagen" : (entry.text ?? ""))
        .accessibilityHint("Toca dos veces para copiar")
    }

    @ViewBuilder private func content(of entry: ClipboardEntry) -> some View {
        switch entry.kind {
        case .text:
            Text(entry.text ?? "")
                .slotsText(16, medium: false, lineHeight: 1.3)
                .foregroundStyle(SlotsColor.textoPrincipal)
                .lineLimit(3)
                .multilineTextAlignment(.leading)
        case .image:
            if let name = entry.imageFileName, let image = SlotImageLoader.thumbnail(fileName: name, maxPixel: 300) {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
                    .frame(width: 64, height: 64)
                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
            } else {
                Image(systemName: "photo").frame(width: 64, height: 64)
            }
        }
    }

    // MARK: - Acciones

    private func reload() { entries = ClipboardHistory.load() }

    private func copy(_ entry: ClipboardEntry) {
        guard ClipboardHistory.copyToPasteboard(entry) else { return }
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
        withAnimation(.easeOut(duration: 0.15)) { copiedId = entry.id }
        Task {
            try? await Task.sleep(for: .milliseconds(1500))
            withAnimation(.easeOut(duration: 0.2)) { if copiedId == entry.id { copiedId = nil } }
        }
    }

    private func saveAsSlot(_ entry: ClipboardEntry) {
        guard let content = ClipboardHistory.slotContent(for: entry) else { return }
        slotRequest = .init(prefill: content)
    }

    /// Acá sí se lee el portapapeles: lo pidió la persona.
    private func saveNow() {
        let result = ClipboardHistory.capture()
        reload()
        withAnimation(.easeOut(duration: 0.2)) {
            switch result {
            case .saved: notice = "Guardado en el historial."
            case .duplicate: notice = "Eso ya estaba guardado."
            case .empty: notice = "No hay nada copiado para guardar."
            case .sensitive: notice = "No se guardó: es contenido sensible."
            }
        }
    }
}
