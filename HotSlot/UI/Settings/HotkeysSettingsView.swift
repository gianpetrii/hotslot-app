import KeyboardShortcuts
import SwiftUI

struct HotkeysSettingsView: View {
    @Environment(AppState.self) private var appState
    @State private var issues: [ShortcutConflict.Issue] = []

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 24) {
                if !issues.isEmpty {
                    SettingsNote(
                        text: trf("Algunos atajos coinciden con otro de %@ o con macOS (%@). No los cambiamos solos: grabá uno distinto desde el panel o restaurá los valores por defecto.", BrandDisplay.name, issues.map(\.shortcutDescription).joined(separator: ", "))
                    )
                }

                SettingsCard {
                    SettingsRow(
                        title: tr("Abrir / cerrar panel"),
                        detail: tr("Slots a la izquierda, historial a la derecha")
                    ) {
                        KeyboardShortcuts.Recorder(for: .togglePanel)
                    }
                    SettingsRow(
                        title: tr("Atajos de cada slot"),
                        detail: tr("Se editan desde el panel: pasá el mouse por un slot y hacé clic en su atajo. Pegar usa ⌘⇧ y guardar usa ⌘⌃ más A, S, D, Q, W.")
                    ) {
                        EmptyView()
                    }
                    SettingsRow(title: tr("Restaurar atajos"), destructive: true) {
                        SettingsPillButton(title: tr("Restaurar")) {
                            appState.confirm?(AppConfirmation(
                                title: tr("¿Restaurar todos los atajos?"),
                                message: tr("Se aplicarán los atajos por defecto (⌘⇧V, pegar ⌘⇧A S D Q W, guardar ⌘⌃ iguales)."),
                                confirmTitle: tr("Restaurar"),
                                destructive: true
                            ) {
                                KeyboardShortcuts.Name.resetAllToDefaults()
                                refreshIssues()
                            })
                        }
                    }
                }

                SettingsNote(
                    text: tr("Si un atajo no responde, otra app puede estar usándolo. Grabá uno nuevo o restaurá los valores por defecto.")
                )
            }
            .padding(.bottom, 8)
        }
        .scrollIndicators(.hidden)
        .foregroundStyle(SlotsColor.textoPrincipal)
        .onAppear(perform: refreshIssues)
        .onReceive(
            NotificationCenter.default.publisher(
                for: Notification.Name("KeyboardShortcuts_shortcutByNameDidChange")
            )
        ) { _ in
            refreshIssues()
        }
    }

    private func refreshIssues() {
        issues = ShortcutConflict.issues()
    }
}
