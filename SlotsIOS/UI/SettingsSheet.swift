import CloudKit
import SwiftUI

/// Ajustes, con el mismo criterio que los del Mac: secciones con filas (título a la izquierda, control a la derecha).
/// Orden: Bibliotecas, Historial, Atajos, Permisos, Ayuda y Acerca de.
struct SettingsSheet: View {
    @Environment(\.dismiss) private var dismiss
    @AppStorage("confirmLibraryDelete") private var confirmLibraryDelete = true
    @AppStorage("hasCompletedOnboarding") private var hasCompletedOnboarding = true
    @AppStorage(ClipboardHistory.limitKey, store: ClipboardHistory.defaults) private var historyLimit = ClipboardHistory.defaultLimit
    @AppStorage(ClipboardHistory.skipSensitiveKey, store: ClipboardHistory.defaults) private var skipSensitive = false
    @State private var iCloudStatus = "Comprobando…"
    @State private var showClearHistory = false
    @State private var historyCount = ClipboardHistory.load().count

    private static let privacyURL = URL(string: "https://hotslot-app.vercel.app/privacy.html")!
    private static let websiteURL = URL(string: "https://hotslot-app.vercel.app")!

    private var version: String {
        let info = Bundle.main.infoDictionary
        let short = info?["CFBundleShortVersionString"] as? String ?? ""
        let build = info?["CFBundleVersion"] as? String ?? ""
        return "\(short) (\(build))"
    }

    /// Pestañas de Ajustes, las mismas que en el Mac (la de Cuenta se suma cuando exista el inicio de sesión).
    enum Tab: String, CaseIterable, Identifiable {
        case general = "General", shortcuts = "Atajos", permissions = "Permisos"
        var id: String { rawValue }
    }

    @State private var tab: Tab = .general

    var body: some View {
        VStack(alignment: .leading, spacing: SlotsSpace.m) {
            SheetHeader(title: "Ajustes") { dismiss() }
            tabBar
            ScrollView {
                VStack(alignment: .leading, spacing: SlotsSpace.l) {
                    Text(tab.rawValue)
                        .slotsText(28, tracking: -0.03, lineHeight: 1.05)
                        .foregroundStyle(SlotsColor.tinta)
                        .accessibilityAddTraits(.isHeader)
                    content(for: tab)
                }
                .padding(.bottom, SlotsSpace.xl)
                // Misma transición que al cambiar de pestaña en el Mac.
                .id("tab-\(tab.rawValue)")
                .transition(.opacity.combined(with: .offset(x: 16)))
            }
            .scrollIndicators(.hidden)
            .animation(.easeOut(duration: 0.22), value: tab)
            .clipped()
        }
        .padding(.horizontal, SlotsSpace.m)
        .padding(.top, 28)
        .slotsSheetStyle()
        .task { await loadICloudStatus() }
        .onChange(of: historyLimit) { _, _ in ClipboardHistory.enforceLimit() }
        .sheet(isPresented: $showClearHistory) {
            ConfirmDeleteSheet(
                title: "¿Vaciar el historial?",
                message: "Se borran todos los ítems guardados en este iPhone. No afecta a tus slots ni al historial del Mac.",
                confirmTitle: "Vaciar historial"
            ) {
                ClipboardHistory.clear()
                historyCount = 0
            }
        }
    }

    private var tabBar: some View {
        HStack(spacing: SlotsSpace.s) {
            ForEach(Tab.allCases) { item in
                let isSelected = item == tab
                Button { withAnimation(.easeOut(duration: 0.22)) { tab = item } } label: {
                    Text(item.rawValue).slotsText(15)
                    .foregroundStyle(isSelected ? .white : SlotsColor.tinta)
                    .padding(.horizontal, 18)
                    .frame(height: 44)
                    .background(isSelected ? SlotsColor.tinta : .white, in: Capsule())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(isSelected ? .isSelected : [])
            }
            Spacer(minLength: 0)
        }
    }

    @ViewBuilder private func content(for tab: Tab) -> some View {
        switch tab {
        case .general:
            block("Bibliotecas") {
                card {
                    row("Confirmar antes de eliminar una biblioteca") {
                        Toggle("", isOn: $confirmLibraryDelete).labelsHidden().tint(SlotsColor.naranja)
                    }
                }
            }
            block("Historial") {
                card {
                    row("Límite: \(historyLimit) ítems") {
                        Stepper("", value: $historyLimit, in: 10...200, step: 10).labelsHidden()
                    }
                    divider
                    row("Ignorar contenido sensible", detail: "No guarda lo que un administrador de contraseñas marca como oculto.") {
                        Toggle("", isOn: $skipSensitive).labelsHidden().tint(SlotsColor.naranja)
                    }
                    divider
                    row("Vaciar historial", destructive: true) {
                        pill("Vaciar", destructive: true) { showClearHistory = true }
                            .disabled(historyCount == 0)
                            .opacity(historyCount == 0 ? 0.4 : 1)
                    }
                }
            }
            block("Ayuda") {
                card {
                    row("Ver la bienvenida otra vez") {
                        pill("Ver") {
                            hasCompletedOnboarding = false
                            dismiss()
                        }
                    }
                    divider
                    row("Política de privacidad") { pill("Abrir") { UIApplication.shared.open(Self.privacyURL) } }
                    divider
                    row("Sitio web") { pill("Abrir") { UIApplication.shared.open(Self.websiteURL) } }
                }
            }
            block("Acerca de") {
                card {
                    row("Versión") { Text(version).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario) }
                    divider
                    row("iCloud", detail: "Tus slots se sincronizan por iCloud con tus otros dispositivos.") {
                        Text(iCloudStatus).slotsText(15, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                    }
                }
            }
        case .shortcuts:
            block("Guardar en el historial", caption: "iPhone no permite gestos propios, pero podés usar los de iOS.") {
                card {
                    row("Guardar en Slots", detail: "Guarda lo que copiaste en el historial, sin abrir la app. Con Siri: «Oye Siri, guardar en Slots».") {
                        pill("Agregar") { UIApplication.shared.open(HistoryShortcut.url) }
                    }
                }
                guide(
                    icon: "hand.tap",
                    title: "Tocar atrás o Botón de Acción",
                    steps: [
                        "Agregá el atajo «Guardar en Slots» con el botón de arriba.",
                        "Tocar atrás: Ajustes › Accesibilidad › Tocar › Tocar atrás, elegí «Doble toque» o «Triple toque» y, en la lista de Atajos, «Guardar en Slots».",
                        "Botón de Acción: Ajustes › Botón de acción › Atajo, y elegí «Guardar en Slots».",
                    ]
                )
                guide(
                    icon: "switch.2",
                    title: "Centro de Control",
                    steps: [
                        "Agregá el atajo «Guardar en Slots» con el botón de arriba.",
                        "Mantené presionado un lugar libre del Centro de Control y tocá «Agregar un control».",
                        "Elegí el control «Atajos» de iOS y, en él, «Guardar en Slots».",
                    ]
                )
            }
            block("Widgets") {
                guide(
                    icon: "square.grid.2x2",
                    title: "Slots en la pantalla de inicio",
                    steps: [
                        "Mantené presionada la pantalla de inicio › «+» › Slots.",
                        "Tocá un slot para copiarlo sin abrir la app. Las flechas pasan de página.",
                    ]
                )
            }
        case .permissions:
            block("Pegar", caption: "Cuando pegás algo copiado en otra app, iOS pregunta si lo permitís. Elegí «Permitir» una vez y no vuelve a preguntar.") {
                card {
                    row("Pegar desde otras apps", detail: "En Ajustes de Slots, elegí «Permitir». Si no ves la opción, usá antes un botón para pegar en Slots.") {
                        pill("Abrir Ajustes") {
                            if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
                        }
                    }
                }
            }
        }
    }

    private func block<Content: View>(_ title: String, caption: String? = nil, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: SlotsSpace.s) {
            Text(title)
                .slotsText(13)
                .foregroundStyle(SlotsColor.textoSecundario)
                .textCase(.uppercase)
            if let caption {
                Text(caption)
                    .slotsText(14, medium: false, lineHeight: 1.35)
                    .foregroundStyle(SlotsColor.textoTerciario)
            }
            content()
        }
    }

    private func card<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(spacing: 0) { content() }
            .background(.white, in: RoundedRectangle(cornerRadius: SlotsRadius.card, style: .continuous))
    }

    // MARK: - Piezas (mismo patrón que SettingsSection y SettingsRow del Mac)

    private var divider: some View {
        Divider().overlay(SlotsColor.linea).padding(.horizontal, SlotsSpace.m)
    }

    private func row<Control: View>(_ title: String, detail: String? = nil, destructive: Bool = false, @ViewBuilder control: () -> Control) -> some View {
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).slotsText(15).foregroundStyle(destructive ? SlotsColor.rosadoTexto : SlotsColor.tinta)
                if let detail {
                    Text(detail).slotsText(13, medium: false, lineHeight: 1.3).foregroundStyle(SlotsColor.textoSecundario)
                }
            }
            Spacer(minLength: 8)
            control()
        }
        .padding(.horizontal, SlotsSpace.m)
        .padding(.vertical, 14)
        .frame(minHeight: 56)
    }

    private func pill(_ title: String, destructive: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .slotsText(14)
                .foregroundStyle(destructive ? SlotsColor.rosadoTexto : SlotsColor.tinta)
                .padding(.horizontal, 14)
                .frame(height: 34)
                .background(destructive ? SlotsColor.rosado : SlotsColor.botonSecundario, in: Capsule())
        }
        .buttonStyle(.plain)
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
