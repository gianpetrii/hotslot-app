import SwiftUI

/// Pantalla de bloqueo: prueba terminada, límite de dispositivos, email sin confirmar o sin verificación.
/// Se va sola cuando vuelve el acceso. Nunca se borra nada.
struct LicenseLockView: View {
    let account: AccountService
    let license: LicenseService
    let subscription: SubscriptionService
    @State private var busy = false
    @State private var message: String?

    var body: some View {
        ZStack {
            SlotsColor.papel.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    content
                    if let message {
                        Text(message).slotsText(14, medium: false).foregroundStyle(SlotsColor.textoSecundario)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    Button(tr("Cerrar sesión")) { account.signOut() }
                        .buttonStyle(.plain)
                        .slotsText(14)
                        .foregroundStyle(SlotsColor.textoSecundario)
                        .padding(.top, 12)
                }
                .padding(.horizontal, SlotsSpace.l)
                .padding(.top, 96)
                .padding(.bottom, SlotsSpace.xl)
            }
            .scrollIndicators(.hidden)
            .disabled(busy)
            .opacity(busy ? 0.8 : 1)
        }
    }

    @ViewBuilder private var content: some View {
        switch license.status {
        case .expired?:
            title(tr("Tu prueba terminó"))
            bodyText(tr("Suscribite para seguir usando Slots en tu iPhone y en tu Mac. Tus slots siguen acá, no se borra nada."))
            primary(trf("Suscribirme · %@ por año", subscription.priceText)) {
                guard let uid = account.profile?.uid else { return }
                await subscription.purchase(uid: uid)
                message = subscription.errorMessage
            }
            secondary(tr("Restaurar compras")) {
                await subscription.restore()
                await refresh()
                if !license.hasAccess { message = subscription.errorMessage ?? message }
            }
            secondary(tr("Ya pagué, actualizar")) { await refresh() }
            Text("Suscripción anual de \(subscription.priceText). Se renueva sola cada año hasta que la canceles desde los ajustes de tu Apple ID, al menos 24 horas antes de la renovación. El pago se cobra a tu cuenta de Apple. [Términos](https://getslots.app/terms.html) · [Privacidad](https://getslots.app/privacy.html)")
                .slotsText(12, medium: false, lineHeight: 1.35)
                .foregroundStyle(SlotsColor.textoSecundario)
                .tint(SlotsColor.textoSecundario)
                .padding(.top, 4)
        case .deviceLimit?:
            title(tr("Ya usás 3 dispositivos"))
            bodyText(tr("Quitá uno para usar Slots en este iPhone."))
            ForEach(license.snapshot?.devices ?? []) { device in
                HStack {
                    Text(device.name).slotsText(16).foregroundStyle(SlotsColor.textoPrincipal)
                    Spacer()
                    Button(tr("Quitar")) {
                        Task { busy = true; await license.check(removing: device.id); await license.check(); busy = false }
                    }
                    .buttonStyle(.plain)
                    .slotsText(14)
                    .foregroundStyle(SlotsColor.rosadoTexto)
                }
                .padding(.vertical, 8)
            }
        case .needsVerification?:
            title(tr("Confirmá tu email"))
            bodyText(tr("Te mandamos un mail con un enlace. Abrilo y después volvé acá."))
            primary(tr("Ya lo confirmé")) {
                await account.reloadUser()
                await refresh()
            }
            secondary(tr("Reenviar email")) {
                do { try await account.resendVerification(); message = tr("Listo, te lo mandamos de nuevo.") }
                catch { message = tr("No se pudo enviar. Probá en un rato.") }
            }
        default:
            title(tr("No pudimos verificar tu cuenta"))
            bodyText(license.offlineExpired
                ? tr("Hace mucho que no nos conectamos. Conectate a internet para seguir.")
                : tr("Revisá tu conexión y probá de nuevo."))
            primary(tr("Reintentar")) { await refresh() }
        }
    }

    private func refresh() async {
        busy = true
        message = nil
        await license.check()
        busy = false
        if !license.hasAccess {
            if license.status == .expired { message = tr("Todavía no vemos el pago. Puede tardar un minuto.") }
            else if let error = license.lastError { message = error }
        }
    }

    private func title(_ text: String) -> some View {
        Text(text).slotsText(32, tracking: -0.035, lineHeight: 1.05).foregroundStyle(SlotsColor.textoPrincipal)
            .fixedSize(horizontal: false, vertical: true).accessibilityAddTraits(.isHeader)
    }

    private func bodyText(_ text: String) -> some View {
        Text(text).slotsText(16, medium: false, lineHeight: 1.35).foregroundStyle(SlotsColor.textoTerciario)
            .fixedSize(horizontal: false, vertical: true)
    }

    private func primary(_ title: String, action: @escaping () async -> Void) -> some View {
        Button { Task { await action() } } label: {
            Text(title).slotsText(16).foregroundStyle(SlotsColor.accionTexto)
                .frame(maxWidth: .infinity).frame(height: 56)
                .background(Capsule().fill(SlotsColor.accionFondo))
        }
        .buttonStyle(.plain)
    }

    private func secondary(_ title: String, action: @escaping () async -> Void) -> some View {
        Button { Task { await action() } } label: {
            Text(title).slotsText(16).foregroundStyle(SlotsColor.textoPrincipal)
                .frame(maxWidth: .infinity).frame(height: 56)
                .background(Capsule().fill(SlotsColor.botonSecundario))
        }
        .buttonStyle(.plain)
    }
}
