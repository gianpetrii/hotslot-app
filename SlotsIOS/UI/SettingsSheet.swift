import CloudKit
import SwiftUI

/// Ajustes: General, Pegar, Abrir Slots más rápido y Ayuda.
struct SettingsSheet: View {
    @Environment(\.dismiss) private var dismiss
    @AppStorage("confirmLibraryDelete") private var confirmLibraryDelete = true
    @AppStorage("hasCompletedOnboarding") private var hasCompletedOnboarding = true
    @AppStorage(ClipboardHistory.limitKey, store: ClipboardHistory.defaults) private var historyLimit = ClipboardHistory.defaultLimit
    @AppStorage(ClipboardHistory.skipSensitiveKey, store: ClipboardHistory.defaults) private var skipSensitive = false
    @State private var iCloudStatus = "Comprobando…"

    private static let privacyURL = URL(string: "https://hotslot-app.vercel.app/privacy.html")!
    private static let websiteURL = URL(string: "https://hotslot-app.vercel.app")!

    private var version: String {
        let info = Bundle.main.infoDictionary
        let short = info?["CFBundleShortVersionString"] as? String ?? ""
        let build = info?["CFBundleVersion"] as? String ?? ""
        return "Slots \(short) (\(build))"
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: SlotsSpace.l) {
                SheetHeader(title: "Ajustes") { dismiss() }

                section("General") {
                    Toggle(isOn: $confirmLibraryDelete) {
                        Text("Confirmar antes de eliminar una biblioteca")
                            .slotsText(15)
                            .foregroundStyle(SlotsColor.tinta)
                    }
                    .tint(SlotsColor.naranja)
                    .padding(SlotsSpace.m)
                    .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
                }

                section("Pegar", caption: "Cuando pegás algo copiado en otra app, iOS pregunta si lo permitís. Elegí «Permitir» una vez y no vuelve a preguntar.") {
                    guide(
                        icon: "doc.on.clipboard",
                        title: "Permitir pegar",
                        steps: [
                            "Tocá «Abrir Ajustes de Slots».",
                            "Tocá «Pegar desde otras apps» y elegí «Permitir».",
                            "Si no ves esa opción, usá antes un botón para pegar en Slots (por ejemplo «Usar» en Nuevo slot) y volvé.",
                        ]
                    )
                    rowButton("Abrir Ajustes de Slots", icon: "gearshape") {
                        if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
                    }
                }

                section("Historial", caption: "Lo que guardás del portapapeles de este iPhone. No se sincroniza y es independiente del historial del Mac.") {
                    guide(
                        icon: "clock.arrow.circlepath",
                        title: "Guardar lo que copiás",
                        steps: [
                            "Tocá «Agregar el atajo a Atajos» (abajo) y confirmá. Si preferís armarlo vos: en Atajos tocá «+» y buscá «Obtener portapapeles».",
                            "Agregá debajo la acción «Guardar en el historial» de Slots y poné «Portapapeles» como contenido.",
                            "Ponele un nombre claro, por ejemplo «Guardar en el historial de Slots», y asignalo a Tocar atrás o al Botón de Acción (Ajustes › Accesibilidad › Tocar › Tocar atrás).",
                            "También podés agregarlo al Centro de Control con el control «Atajos» de iOS.",
                            "Para usarlo: copiá en cualquier app y tocá dos veces la tapa. Guarda sin abrir Slots y sin avisos.",
                        ]
                    )
                    rowButton("Agregar el atajo a Atajos", icon: "plus.circle") { UIApplication.shared.open(HistoryShortcut.url) }
                    Stepper("Límite: \(historyLimit) ítems", value: $historyLimit, in: 10...200, step: 10)
                        .slotsText(15)
                        .foregroundStyle(SlotsColor.tinta)
                        .padding(SlotsSpace.m)
                        .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
                        .onChange(of: historyLimit) { _, _ in ClipboardHistory.enforceLimit() }
                    Toggle(isOn: $skipSensitive) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Ignorar contenido sensible").slotsText(15).foregroundStyle(SlotsColor.tinta)
                            Text("No guarda lo que un administrador de contraseñas marca como oculto.")
                                .slotsText(13, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                        }
                    }
                    .tint(SlotsColor.naranja)
                    .padding(SlotsSpace.m)
                    .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
                }

                section("Abrir Slots más rápido", caption: "iPhone no permite gestos propios, pero podés usar los de iOS.") {
                    guide(
                        icon: "hand.tap",
                        title: "Tocar atrás",
                        steps: [
                            "Abrí Ajustes › Accesibilidad › Tocar › Tocar atrás.",
                            "Elegí «Doble toque» o «Triple toque».",
                            "En la lista de Atajos, elegí «Abrir Slots» o «Copiar slot».",
                        ]
                    )
                    guide(
                        icon: "button.horizontal.top.press",
                        title: "Botón de Acción",
                        steps: [
                            "Abrí Ajustes › Botón de acción.",
                            "Deslizá hasta «Control» (o «Atajo») y tocá «Elegir».",
                            "Buscá «Abrir Slots» o «Copiar slot». Solo iPhones que tienen el botón.",
                        ]
                    )
                    guide(
                        icon: "switch.2",
                        title: "Centro de Control y pantalla de bloqueo",
                        steps: [
                            "Mantené presionado un lugar libre del Centro de Control y tocá «Agregar un control».",
                            "Elegí los controles de Slots. «Copiar slot» te deja elegir qué slot.",
                            "En la pantalla de bloqueo: mantenela presionada › Personalizar › los botones de abajo.",
                        ]
                    )
                    guide(
                        icon: "square.grid.2x2",
                        title: "Widgets",
                        steps: [
                            "Mantené presionada la pantalla de inicio › «+» › Slots.",
                            "Tocá un slot para copiarlo sin abrir la app. Las flechas pasan de página.",
                        ]
                    )
                }

                section("Ayuda") {
                    rowButton("Ver la bienvenida otra vez", icon: "play.circle") {
                        hasCompletedOnboarding = false
                        dismiss()
                    }
                    infoRow("iCloud", value: iCloudStatus)
                    linkRow("Política de privacidad", url: Self.privacyURL)
                    linkRow("Sitio web", url: Self.websiteURL)
                    Text("Tus slots se sincronizan por iCloud con tus otros dispositivos.")
                        .slotsText(13, medium: false)
                        .foregroundStyle(SlotsColor.textoSecundario)
                    Text(version)
                        .slotsText(13, medium: false)
                        .foregroundStyle(SlotsColor.textoSecundario)
                }
            }
            .padding(.horizontal, SlotsSpace.m)
            .padding(.top, 28)
            .padding(.bottom, SlotsSpace.xl)
        }
        .scrollIndicators(.hidden)
        .slotsSheetStyle()
        .task { await loadICloudStatus() }
    }

    // MARK: - Piezas

    private func section<Content: View>(_ title: String, caption: String? = nil, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: SlotsSpace.s) {
            Text(title)
                .slotsText(24, tracking: -0.02, lineHeight: 1.1)
                .foregroundStyle(SlotsColor.tinta)
                .accessibilityAddTraits(.isHeader)
            if let caption {
                Text(caption)
                    .slotsText(15, medium: false, lineHeight: 1.4)
                    .foregroundStyle(SlotsColor.textoTerciario)
            }
            content()
        }
    }

    private func rowButton(_ title: String, icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Image(systemName: icon).font(.system(size: 15, weight: .medium))
                Text(title).slotsText(15)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right").font(.system(size: 12, weight: .semibold)).foregroundStyle(SlotsColor.textoSecundario)
            }
            .foregroundStyle(SlotsColor.tinta)
            .padding(.horizontal, SlotsSpace.m)
            .frame(height: 56)
            .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    private func linkRow(_ title: String, url: URL) -> some View {
        rowButton(title, icon: "arrow.up.right") { UIApplication.shared.open(url) }
    }

    private func infoRow(_ title: String, value: String) -> some View {
        HStack {
            Text(title).slotsText(15).foregroundStyle(SlotsColor.tinta)
            Spacer()
            Text(value).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario)
        }
        .padding(.horizontal, SlotsSpace.m)
        .frame(height: 56)
        .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
    }

    private func loadICloudStatus() async {
        let status = try? await CKContainer(identifier: "iCloud.com.hotslot.app").accountStatus()
        switch status {
        case .available: iCloudStatus = "Activo"
        case .noAccount: iCloudStatus = "Sin cuenta de iCloud"
        case .restricted: iCloudStatus = "Restringido"
        case .temporarilyUnavailable: iCloudStatus = "No disponible por ahora"
        default: iCloudStatus = "No se pudo comprobar"
        }
    }

    private func guide(icon: String, title: String, steps: [String]) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                Image(systemName: icon)
                    .font(.system(size: 16, weight: .medium))
                    .foregroundStyle(.white)
                    .frame(width: 36, height: 36)
                    .background(SlotsColor.tinta, in: Circle())
                Text(title).slotsText(17).foregroundStyle(SlotsColor.tinta)
            }
            ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                HStack(alignment: .top, spacing: 10) {
                    Text("\(index + 1)")
                        .slotsText(12)
                        .foregroundStyle(SlotsColor.tinta)
                        .frame(width: 22, height: 22)
                        .background(SlotsColor.botonSecundario, in: Circle())
                    Text(step)
                        .slotsText(15, medium: false, lineHeight: 1.35)
                        .foregroundStyle(SlotsColor.textoTerciario)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
        .padding(SlotsSpace.m)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
    }
}
