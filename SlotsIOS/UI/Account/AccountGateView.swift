import SwiftUI

/// Estado de la pantalla de inicio de sesión (mismos pasos que el Mac: opciones, email, restablecer).
@MainActor @Observable
final class AccountFlow {
    enum Screen { case options, email, reset, resetSent }
    enum Mode { case signIn, signUp }

    var screen: Screen = .options
    var mode: Mode = .signUp
    var email = ""
    var password = ""
    var showPassword = false
    var errorMessage: String?
    var isBusy = false

    let account: AccountService
    init(account: AccountService) { self.account = account }

    func go(_ next: Screen) {
        errorMessage = nil
        withAnimation(.easeOut(duration: 0.25)) { screen = next }
    }

    func back() {
        switch screen {
        case .options: break
        case .email: go(.options)
        case .reset, .resetSent: go(.email)
        }
    }

    func signInWithApple() { run { try await self.account.signInWithApple() } }
    func signInWithGoogle() { run { try await self.account.signInWithGoogle() } }

    func submitEmail() {
        let address = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard address.contains("@"), address.contains(".") else { errorMessage = tr("Revisá el email."); return }
        guard !password.isEmpty else {
            errorMessage = mode == .signUp ? tr("Elegí una contraseña.") : tr("Escribí tu contraseña.")
            return
        }
        run {
            if self.mode == .signUp {
                try await self.account.signUp(email: address, password: self.password)
            } else {
                try await self.account.signIn(email: address, password: self.password)
            }
        }
    }

    func sendReset() {
        let address = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard address.contains("@"), address.contains(".") else { errorMessage = tr("Revisá el email."); return }
        guard !isBusy else { return }
        isBusy = true
        errorMessage = nil
        Task {
            defer { isBusy = false }
            do {
                try await account.sendPasswordReset(email: address)
                go(.resetSent)
            } catch let failure as AccountService.Failure {
                errorMessage = failure.message.isEmpty ? nil : failure.message
            } catch {
                errorMessage = tr("No se pudo completar. Probá de nuevo.")
            }
        }
    }

    /// Cancelar Apple o Google no muestra error. Al entrar, la pantalla se retira sola (cambia la sesión).
    private func run(_ work: @escaping () async throws -> Void) {
        guard !isBusy else { return }
        isBusy = true
        errorMessage = nil
        Task {
            defer { isBusy = false }
            do {
                try await work()
                password = ""
            } catch let failure as AccountService.Failure {
                errorMessage = failure.message.isEmpty ? nil : failure.message
            } catch {
                errorMessage = tr("No se pudo completar. Probá de nuevo.")
            }
        }
    }
}

/// Inicio de sesión obligatorio: ocupa toda la pantalla hasta que haya cuenta.
struct AccountGateView: View {
    @State private var flow: AccountFlow
    @FocusState private var focus: Field?
    private enum Field { case email, password }

    private static let privacyURL = "https://getslots.app/privacy.html"
    private static let termsURL = "https://getslots.app/terms.html"

    init(account: AccountService) { _flow = State(initialValue: AccountFlow(account: account)) }

    var body: some View {
        ZStack {
            SlotsColor.papel.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    switch flow.screen {
                    case .options: options
                    case .email: emailForm
                    case .reset: resetForm
                    case .resetSent: resetSent
                    }
                }
                .id(flow.screen)
                .transition(.opacity.combined(with: .offset(x: 16)))
                .padding(.horizontal, SlotsSpace.l)
                .padding(.top, 72)
                .padding(.bottom, SlotsSpace.xl)
            }
            .scrollIndicators(.hidden)
            .scrollDismissesKeyboard(.interactively)
            .animation(.easeOut(duration: 0.25), value: flow.screen)
            .disabled(flow.isBusy)
            .opacity(flow.isBusy ? 0.8 : 1)
            .overlay(alignment: .topLeading) {
                if flow.screen != .options {
                    Button { flow.back() } label: {
                        Image(systemName: "chevron.left")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundStyle(SlotsColor.textoPrincipal)
                            .frame(width: 44, height: 44)
                            .background(Circle().fill(SlotsColor.botonSecundario))
                    }
                    .buttonStyle(.plain)
                    .padding(.leading, SlotsSpace.m)
                    .padding(.top, 8)
                    .accessibilityLabel(tr("Volver"))
                }
            }
        }
    }

    // MARK: Opciones

    private var options: some View {
        Group {
            eyebrow(tr("30 días gratis"))
            title(tr("Iniciá sesión para usar Slots"))
            bodyText(tr("Tu prueba gratis de 30 días empieza con tu cuenta. Después, US$ 9,99 por año para Mac y iPhone."))
            VStack(spacing: 10) {
                Button { flow.signInWithApple() } label: {
                    HStack(spacing: 10) {
                        Image(systemName: "applelogo").font(.system(size: 18, weight: .medium)).offset(y: -1)
                        Text(tr("Continuar con Apple")).slotsText(16)
                    }
                    .foregroundStyle(SlotsColor.accionTexto)
                    .frame(maxWidth: .infinity).frame(height: 56)
                    .background(Capsule().fill(SlotsColor.accionFondo))
                }
                Button { flow.signInWithGoogle() } label: {
                    HStack(spacing: 10) {
                        Image("GoogleG").resizable().frame(width: 18, height: 18)
                        Text(tr("Continuar con Google")).slotsText(16).foregroundStyle(SlotsColor.textoPrincipal)
                    }
                    .frame(maxWidth: .infinity).frame(height: 56)
                    .background(Capsule().fill(SlotsColor.tarjeta))
                    .overlay(Capsule().strokeBorder(SlotsColor.linea, lineWidth: 1))
                }
                Button { flow.go(.email) } label: {
                    Text(tr("Continuar con email")).slotsText(16).foregroundStyle(SlotsColor.textoPrincipal)
                        .frame(maxWidth: .infinity).frame(height: 56)
                        .background(Capsule().fill(SlotsColor.botonSecundario))
                }
            }
            .buttonStyle(.plain)
            .padding(.top, 8)
            errorLine
            Text(LocalizedStringKey(trf("Al continuar aceptás los [Términos](%@) y la [Política de privacidad](%@).", Self.termsURL, Self.privacyURL)))
                .slotsText(12, medium: false)
                .foregroundStyle(SlotsColor.textoSecundario)
                .tint(SlotsColor.textoSecundario)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.top, 8)
        }
    }

    // MARK: Email

    private var emailForm: some View {
        Group {
            eyebrow(tr("Continuar con email"))
            title(flow.mode == .signUp ? tr("Creá tu cuenta") : tr("Entrá a tu cuenta"))
            bodyText(flow.mode == .signUp
                ? tr("Elegí una contraseña de al menos 6 caracteres.")
                : tr("Escribí el email y la contraseña con los que te registraste."))
            field(tr("Email"), text: $flow.email, secure: false, target: .email)
                .padding(.top, 4)
            field(tr("Contraseña"), text: $flow.password, secure: true, target: .password)
            errorLine
            primaryButton(flow.mode == .signUp ? tr("Crear cuenta") : tr("Entrar")) { flow.submitEmail() }
            HStack {
                Button(flow.mode == .signUp ? tr("¿Ya tenés cuenta? Entrá") : tr("¿No tenés cuenta? Creá una")) {
                    flow.mode = flow.mode == .signUp ? .signIn : .signUp
                    flow.errorMessage = nil
                }
                Spacer()
                if flow.mode == .signIn {
                    Button(tr("Olvidé mi contraseña")) { flow.go(.reset) }
                }
            }
            .buttonStyle(.plain)
            .slotsText(14)
            .foregroundStyle(SlotsColor.textoSecundario)
            .padding(.top, 4)
        }
        .onAppear { focus = .email }
    }

    private var resetForm: some View {
        Group {
            eyebrow(tr("Restablecer contraseña"))
            title(tr("¿Cuál es tu email?"))
            bodyText(tr("Te mandamos un mail para que elijas una contraseña nueva."))
            field(tr("Email"), text: $flow.email, secure: false, target: .email).padding(.top, 4)
            errorLine
            primaryButton(tr("Enviarme el mail")) { flow.sendReset() }
        }
        .onAppear { focus = .email }
    }

    private var resetSent: some View {
        Group {
            title(tr("Revisá tu mail"))
            bodyText(trf("Mandamos un mail a %@. Abrí el link para elegir una contraseña nueva. Si no te llega, fijate en spam.", flow.email.trimmingCharacters(in: .whitespacesAndNewlines)))
            primaryButton(tr("Volver a entrar")) { flow.mode = .signIn; flow.go(.email) }.padding(.top, 4)
        }
    }

    // MARK: Piezas

    private func eyebrow(_ text: String) -> some View {
        Text(text).slotsText(13).foregroundStyle(SlotsColor.textoSecundario)
    }

    private func title(_ text: String) -> some View {
        Text(text)
            .slotsText(32, tracking: -0.035, lineHeight: 1.05)
            .foregroundStyle(SlotsColor.textoPrincipal)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
    }

    private func bodyText(_ text: String) -> some View {
        Text(text)
            .slotsText(16, medium: false, lineHeight: 1.35)
            .foregroundStyle(SlotsColor.textoTerciario)
            .fixedSize(horizontal: false, vertical: true)
    }

    @ViewBuilder private var errorLine: some View {
        if let message = flow.errorMessage {
            Text(message)
                .slotsText(14, medium: false)
                .foregroundStyle(SlotsColor.rosadoTexto)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private func primaryButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title).slotsText(16).foregroundStyle(SlotsColor.accionTexto)
                .frame(maxWidth: .infinity).frame(height: 56)
                .background(Capsule().fill(SlotsColor.accionFondo))
        }
        .buttonStyle(.plain)
    }

    private func field(_ placeholder: String, text: Binding<String>, secure: Bool, target: Field) -> some View {
        Group {
            if secure && !flow.showPassword {
                SecureField(placeholder, text: text)
                    .textContentType(flow.mode == .signUp ? .newPassword : .password)
            } else {
                TextField(placeholder, text: text)
                    .textContentType(secure ? .password : .emailAddress)
                    .keyboardType(secure ? .default : .emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            }
        }
        .slotsText(16, medium: false)
        .foregroundStyle(SlotsColor.textoPrincipal)
        .focused($focus, equals: target)
        .submitLabel(target == .email && flow.screen == .email ? .next : .go)
        .onSubmit {
            if target == .email && flow.screen == .email { focus = .password }
            else if flow.screen == .reset { flow.sendReset() }
            else { flow.submitEmail() }
        }
        .padding(.leading, 16).padding(.trailing, secure ? 6 : 16)
        .frame(height: 56)
        .overlay(alignment: .trailing) {
            if secure {
                Button { flow.showPassword.toggle(); focus = target } label: {
                    Image(systemName: flow.showPassword ? "eye.slash" : "eye")
                        .font(.system(size: 16, weight: .medium))
                        .foregroundStyle(SlotsColor.textoSecundario)
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(flow.showPassword ? tr("Ocultar contraseña") : tr("Mostrar contraseña"))
            }
        }
        .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(SlotsColor.tarjeta))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(focus == target ? SlotsColor.naranja : SlotsColor.linea, lineWidth: focus == target ? 2 : 1)
        )
    }
}
