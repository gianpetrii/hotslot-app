import PhotosUI
import SwiftUI
import UniformTypeIdentifiers

/// Hoja «Nuevo slot» (handoff `10` y `11`).
struct NewSlotSheet: View {
    struct Request: Identifiable {
        let id = UUID()
        /// Slot vacío que se va a llenar; `nil` usa el primer vacío de la biblioteca o agrega uno.
        var slotId: UUID?
        /// Abrir ya con lo que hay en el portapapeles («Guardar como slot»).
        var useClipboard = false
        /// Desde la card «Nuevo slot»: siempre agrega uno al final, sin llenar un hueco.
        var atEnd = false
        /// Contenido ya elegido (por ejemplo, un ítem del historial).
        var prefill: ClipContent?
    }

    enum Kind: String, CaseIterable, Identifiable {
        case text = "Texto", image = "Imagen", file = "Archivo"
        var id: String { rawValue }
        var icon: String {
            switch self {
            case .text: return "text.alignleft"
            case .image: return "photo"
            case .file: return "doc"
            }
        }
    }

    let request: Request
    /// Avisa el id del slot guardado y su biblioteca.
    var onSaved: (UUID, UUID) -> Void = { _, _ in }

    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss

    @State private var kind: Kind = .text
    @State private var text = ""
    /// Imagen o archivo elegido.
    @State private var attachment: ClipContent?
    @State private var name = ""
    @State private var nameEdited = false
    @State private var noName = false
    @State private var libraryId = UUID()
    @State private var clipboardAvailable = false
    @State private var photoItem: PhotosPickerItem?
    @State private var showPhotos = false
    @State private var showFiles = false
    @State private var showCamera = false
    @State private var showNewLibrary = false
    @FocusState private var focus: Field?

    private enum Field { case content, name }

    /// El simulador y algunos equipos no tienen cámara: en ese caso no se ofrece «Tomar foto».
    private var cameraAvailable: Bool { UIImagePickerController.isSourceTypeAvailable(.camera) }

    private var content: ClipContent? {
        switch kind {
        case .text:
            let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? nil : .text(trimmed)
        case .image:
            if case .image = attachment { return attachment }
            return nil
        case .file:
            if case .file = attachment { return attachment }
            return nil
        }
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                SheetHeader(title: tr("Nuevo slot")) { dismiss() }

                if clipboardAvailable, content == nil {
                    ClipboardCard(actionTitle: "Usar", action: useClipboard)
                }

                contentField

                VStack(spacing: SlotsSpace.s) {
                    FieldLabel(text: tr("Tipo"))
                    HStack(spacing: SlotsSpace.s) {
                        ForEach(Kind.allCases) { option in kindButton(option) }
                    }
                }

                VStack(spacing: SlotsSpace.s) {
                    FieldLabel(text: tr("Nombre de la tarjeta"))
                    SheetTextField(placeholder: noName ? tr("Sin nombre") : suggestedName, text: $name, isFocused: focus == .name)
                        .focused($focus, equals: .name)
                        .onChange(of: name) { _, _ in if focus == .name { nameEdited = true } }
                        .disabled(noName)
                        .opacity(noName ? 0.5 : 1)
                    Button {
                        noName.toggle()
                        if noName { name = ""; focus = nil }
                    } label: {
                        HStack(spacing: 8) {
                            Image(systemName: noName ? "checkmark.square.fill" : "square")
                                .foregroundStyle(noName ? SlotsColor.naranja : SlotsColor.textoSecundario)
                            Text(tr("Dejar sin nombre, para ver más del texto"))
                                .slotsText(14, medium: false)
                                .foregroundStyle(SlotsColor.textoSecundario)
                            Spacer(minLength: 0)
                        }
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(noName ? .isSelected : [])
                }

                VStack(spacing: SlotsSpace.s) {
                    FieldLabel(text: tr("Biblioteca"))
                    LibraryPicker(libraries: model.libraries, selection: $libraryId) { showNewLibrary = true }
                }

                SheetPrimaryButton(title: tr("Guardar slot"), action: save)
                    .disabled(content == nil)
                    .padding(.top, SlotsSpace.s)
            }
            .padding(.horizontal, SlotsSpace.m)
            .padding(.top, 28)
            .padding(.bottom, SlotsSpace.m)
        }
        .scrollDismissesKeyboard(.interactively)
        .scrollIndicators(.hidden)
        .onAppear(perform: setUp)
        .photosPicker(isPresented: $showPhotos, selection: $photoItem, matching: .images)
        .onChange(of: photoItem) { _, item in loadPhoto(item) }
        .fileImporter(isPresented: $showFiles, allowedContentTypes: kind == .image ? [.image] : [.item]) { result in
            guard case .success(let url) = result else { return }
            importFile(url)
        }
        .sheet(isPresented: $showNewLibrary) {
            NewLibrarySheet { libraryId = $0 }
        }
        .fullScreenCover(isPresented: $showCamera) {
            CameraPicker { image in
                if let jpeg = image.jpegData(compressionQuality: 0.92),
                   let saved = SlotFiles.saveImage(data: jpeg, type: .jpeg) {
                    kind = .image
                    attachment = saved
                }
            }
            .ignoresSafeArea()
        }
        .slotsSheetStyle()
    }

    // MARK: - Contenido

    @ViewBuilder private var contentField: some View {
        switch kind {
        case .text:
            TextField(tr("Escribí o pegá el texto"), text: $text, axis: .vertical)
                .font(SlotsFont.regular(17))
                .foregroundStyle(SlotsColor.textoPrincipal)
                .lineLimit(3...8)
                .focused($focus, equals: .content)
                .padding(SlotsSpace.m)
                .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        case .image:
            if case .image(let fileName) = attachment {
                imagePreview(fileName)
            } else {
                VStack(spacing: SlotsSpace.s) {
                    if cameraAvailable {
                        pickButton(tr("Tomar foto"), icon: "camera") { showCamera = true }
                    }
                    HStack(spacing: SlotsSpace.s) {
                        pickButton(tr("Elegir de Fotos"), icon: "photo.on.rectangle") { showPhotos = true }
                        pickButton(tr("Archivos"), icon: "folder") { showFiles = true }
                    }
                }
            }
        case .file:
            if case .file = attachment, let attachment {
                HStack(spacing: SlotsSpace.s) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(attachment.fileName).slotsText(15).foregroundStyle(SlotsColor.textoPrincipal).lineLimit(1)
                        Text(attachment.fileDetail).slotsText(13, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                    }
                    Spacer()
                    changeButton { showFiles = true }
                }
                .padding(SlotsSpace.m)
                .background(SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
            } else {
                pickButton(tr("Elegir archivo"), icon: "folder") { showFiles = true }
            }
        }
    }

    private func imagePreview(_ fileName: String) -> some View {
        ZStack {
            SlotsColor.naranja
            if let image = SlotImageLoader.thumbnail(fileName: fileName, maxPixel: 1200) {
                Image(uiImage: image).resizable().scaledToFill()
            }
        }
        .frame(height: 150)
        .frame(maxWidth: .infinity)
        .clipShape(RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        .overlay(alignment: .topTrailing) {
            Menu {
                if cameraAvailable { Button(tr("Tomar foto"), systemImage: "camera") { showCamera = true } }
                Button(tr("Elegir de Fotos"), systemImage: "photo.on.rectangle") { showPhotos = true }
                Button(tr("Archivos"), systemImage: "folder") { showFiles = true }
            } label: {
                changeLabel.background(.white.opacity(0.85), in: Capsule())
            }
            .padding(10)
        }
        .overlay(alignment: .bottomLeading) {
            if let size = SlotImageLoader.pixelSize(fileName: fileName) {
                Text(trf("Imagen · %lld × %lld", Int(size.width), Int(size.height)))
                    .slotsText(13)
                    .foregroundStyle(.white)
                    .shadow(color: .black.opacity(0.4), radius: 3)
                    .padding(12)
            }
        }
    }

    private var changeLabel: some View {
        Text(tr("Cambiar"))
            .slotsText(13)
            .foregroundStyle(SlotsColor.textoPrincipal)
            .padding(.horizontal, 14)
            .frame(height: 34)
    }

    private func changeButton(_ action: @escaping () -> Void) -> some View {
        Button(action: action) { changeLabel.background(SlotsColor.botonSecundario, in: Capsule()) }
            .buttonStyle(.plain)
    }

    private func pickButton(_ title: String, icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: SlotsSpace.s) {
                Image(systemName: icon).font(.system(size: 15, weight: .medium))
                Text(title).slotsText(15)
            }
            .foregroundStyle(SlotsColor.textoPrincipal)
            .frame(maxWidth: .infinity)
            .frame(height: 72)
            .overlay {
                RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous)
                    .strokeBorder(SlotsColor.bordePunteado, style: StrokeStyle(lineWidth: 1.5, dash: [5, 4]))
            }
            .contentShape(RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    private func kindButton(_ option: Kind) -> some View {
        let isSelected = option == kind
        return Button {
            kind = option
            if option == .text { focus = .content }
        } label: {
            VStack(spacing: SlotsSpace.s) {
                Image(systemName: option.icon).font(.system(size: 16, weight: .medium))
                Text(tr(option.rawValue)).slotsText(13)
            }
            .foregroundStyle(isSelected ? .white : SlotsColor.textoPrincipal)
            .frame(maxWidth: .infinity)
            .frame(height: 72)
            .background(isSelected ? SlotsColor.naranja : SlotsColor.tarjeta, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    // MARK: - Acciones

    /// Nombre sugerido según el contenido: el dominio de un link, el nombre del archivo, etc.
    private var suggestedName: String {
        guard let content else { return "" }
        switch content {
        case .text(let string):
            if string.lowercased().hasPrefix("http"), !string.contains(where: \.isWhitespace), let host = URL(string: string)?.host {
                return host.hasPrefix("www.") ? String(host.dropFirst(4)) : host
            }
            if let hex = SlotCardText.hexColor(string) { return hex }
            let words = string.split(whereSeparator: \.isWhitespace)
            let name = words.prefix(4).joined(separator: " ")
            return words.count > 4 || name.count > 28 ? String(name.prefix(28)).trimmingCharacters(in: .whitespaces) + "…" : name
        case .image: return tr("Imagen")
        case .file: return content.fileName
        }
    }

    private func setUp() {
        libraryId = request.slotId.flatMap { model.store.slot(id: $0)?.libraryId } ?? model.activeLibraryId
        clipboardAvailable = ClipboardReader.hasContent
        if let prefill = request.prefill {
            switch prefill {
            case .text(let string): kind = .text; text = string
            case .image: kind = .image; attachment = prefill
            case .file: kind = .file; attachment = prefill
            }
        } else if request.useClipboard {
            useClipboard()
        }
    }

    /// Acá sí se lee el portapapeles: lo pidió la persona. El tipo se detecta solo.
    private func useClipboard() {
        guard let pasted = ClipboardReader.read() else {
            clipboardAvailable = false
            return
        }
        switch pasted {
        case .text(let string):
            kind = .text
            text = string
        case .image:
            kind = .image
            attachment = pasted
        case .file:
            kind = .file
            attachment = pasted
        }
    }

    private func loadPhoto(_ item: PhotosPickerItem?) {
        guard let item else { return }
        Task {
            guard let data = try? await item.loadTransferable(type: Data.self) else { return }
            let type = item.supportedContentTypes.first
            if let saved = SlotFiles.saveImage(data: data, type: type) {
                kind = .image
                attachment = saved
            }
            photoItem = nil
        }
    }

    private func importFile(_ url: URL) {
        if kind == .image {
            let scoped = url.startAccessingSecurityScopedResource()
            defer { if scoped { url.stopAccessingSecurityScopedResource() } }
            guard let data = try? Data(contentsOf: url) else { return }
            attachment = SlotFiles.saveImage(data: data, type: UTType(filenameExtension: url.pathExtension))
        } else {
            attachment = SlotFiles.importFile(from: url)
        }
    }

    private func save() {
        guard let content else { return }
        let title = nameEdited && !name.trimmingCharacters(in: .whitespaces).isEmpty ? name : (name.isEmpty ? suggestedName : name)
        guard let id = model.saveNewSlot(content: content, title: title, noName: noName, libraryId: libraryId, intoSlotId: request.slotId, atEnd: request.atEnd) else { return }
        onSaved(id, libraryId)
        dismiss()
    }
}

/// Cámara del sistema para «Tomar foto».
struct CameraPicker: UIViewControllerRepresentable {
    let onPicked: (UIImage) -> Void
    @Environment(\.dismiss) private var dismiss

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ controller: UIImagePickerController, context: Context) {}

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let parent: CameraPicker
        init(_ parent: CameraPicker) { self.parent = parent }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let image = info[.originalImage] as? UIImage { parent.onPicked(image) }
            parent.dismiss()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) { parent.dismiss() }
    }
}
