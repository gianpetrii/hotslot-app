import AppKit
import SwiftUI

/// Tarjeta de inicio de sesión (diseño de Dante, `05-flujos/cuenta`): 440 de ancho, radio 28, botones de 52.
struct AccountCardView: View {
    @Bindable var model: AccountFlowModel
    @FocusState private var focus: Field?
    @State private var hoveredField: Field?
    @State private var flashingDismiss = false

    private enum Field { case email, password }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            switch model.screen {
            case .options: options
            case .email: emailForm
            case .reset: resetForm
            case .resetSent: resetSent
            case .done: done
            case .confirmDelete: confirmDelete
            case .confirm: confirmCard
            }
        }
        .id(model.screen)
        .transition(.asymmetric(
            insertion: .opacity.combined(with: .offset(x: 16)),
            removal: .opacity
        ))
        .padding(EdgeInsets(top: 32, leading: 28, bottom: 24, trailing: 28))
        .frame(width: 440)
        .background(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .fill(SlotsColor.tarjeta)
                .shadow(color: Color(slotsHex: 0x28190A, opacity: 0.30), radius: 40, y: 30)
        )
        .overlay(alignment: .topLeading) {
            if model.screen == .email || model.screen == .reset || model.screen == .resetSent {
                backButton.padding(20)
            }
        }
        .animation(.easeOut(duration: 0.25), value: model.screen)
        .disabled(model.isBusy)
        .opacity(model.isBusy ? 0.8 : 1)
    }

    // MARK: 1 · Opciones

    private var options: some View {
        Group {
            SlotsLogoMark(height: 40)
            if model.mandatory {
                eyebrow(tr("30 días gratis"))
                title(tr("Iniciá sesión para usar Slots"))
                bodyText(tr("Tu prueba gratis de 30 días empieza con tu cuenta. Después, USD 9,99 por año para Mac y iPhone."))
            } else {
                if model.isFirstRun { eyebrow(tr("Último paso · opcional")) }
                title(tr("Creá tu cuenta de Slots"))
                bodyText(tr("Así vas a poder guardar tu licencia en tu cuenta y, cuando llegue la sincronización, tener tus slots también en el iPhone."))
            }

            VStack(spacing: 8) {
                if model.account.isAppleSignInAvailable {
                Button { model.signInWithApple() } label: {
                    HStack(spacing: 10) {
                        Image(systemName: "applelogo")
                            .font(.system(size: 18, weight: .medium))
                            .foregroundStyle(SlotsColor.accionTexto)
                            .offset(y: -1)
                        Text(tr("Continuar con Apple"))
                            .font(SettingsStyle.medium(16))
                            .foregroundStyle(SlotsColor.accionTexto)
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: 52)
                    .background(Capsule(style: .continuous).fill(SlotsColor.accionFondo))
                    .contentShape(Capsule())
                }
                .buttonStyle(TutorialPressStyle(scale: 0.95))
                .modifier(PillHover())
                }

                Button { model.signInWithGoogle() } label: {
                    HStack(spacing: 10) {
                        Image("GoogleG")
                            .resizable()
                            .frame(width: 18, height: 18)
                        Text(tr("Continuar con Google"))
                            .font(SettingsStyle.medium(16))
                            .foregroundStyle(SlotsColor.textoPrincipal)
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: 52)
                    .background(Capsule(style: .continuous).fill(SlotsColor.tarjeta))
                    .overlay(Capsule(style: .continuous).strokeBorder(SettingsStyle.borde, lineWidth: 1))
                    .contentShape(Capsule())
                }
                .buttonStyle(TutorialPressStyle(scale: 0.95))
                .modifier(PillHover())

                Button { model.go(.email) } label: {
                    Text(tr("Continuar con email"))
                        .font(SettingsStyle.medium(16))
                        .foregroundStyle(SlotsColor.textoPrincipal)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(Capsule(style: .continuous).fill(SlotsColor.teclaFondo))
                        .contentShape(Capsule())
                }
                .buttonStyle(TutorialPressStyle(scale: 0.95))
                .modifier(PillHover())
            }
            .padding(.top, 4)

            errorLine

            if !model.mandatory {
            Button(tr("Ahora no")) {
                // El clic se ve un instante antes de que la tarjeta se vaya.
                flashingDismiss = true
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.16) { model.onFinish() }
            }
                .buttonStyle(TextLinkPressStyle(forced: flashingDismiss))
                .font(SettingsStyle.medium(14))
                .foregroundStyle(SlotsColor.textoPrincipal)
                .modifier(TextHover())
                .frame(maxWidth: .infinity)
                .padding(.top, 4)
            } else {
                // Con el login obligatorio la tarjeta tapa la pantalla: tiene que haber una salida.
                Button(tr("Salir de Slots")) { NSApp.terminate(nil) }
                    .buttonStyle(TextLinkPressStyle())
                    .font(SettingsStyle.medium(14))
                    .foregroundStyle(SlotsColor.textoPrincipal)
                    .modifier(TextHover())
                    .frame(maxWidth: .infinity)
                    .padding(.top, 4)
            }

            // `LocalizedStringKey` para que el enlace en Markdown se dibuje como enlace y no como texto.
            Text(LocalizedStringKey(tr("Al continuar aceptás la [Política de privacidad](https://getslots.app/privacy.html).")))
                .font(SettingsStyle.regular(12))
                .foregroundStyle(SlotsColor.textoSecundario)
                .tint(SlotsColor.textoSecundario)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
        }
    }

    // MARK: 2 · Email y contraseña

    private var emailForm: some View {
        Group {
            Spacer().frame(height: 28)
            eyebrow(tr("Continuar con email"))
            title(model.mode == .signUp ? tr("Creá tu cuenta") : tr("Entrá a tu cuenta"))
            bodyText(model.mode == .signUp
                ? tr("Elegí una contraseña de al menos 6 caracteres.")
                : tr("Escribí el email y la contraseña con los que te registraste."))

            field(tr("Email"), text: $model.email, secure: false, focus: .email)
                .padding(.top, 4)
            field(tr("Contraseña"), text: $model.password, secure: true, focus: .password)

            errorLine

            primaryButton(model.mode == .signUp ? tr("Crear cuenta") : tr("Entrar")) { model.submitEmail() }

            HStack {
                Button(model.mode == .signUp ? tr("¿Ya tenés cuenta? Entrá") : tr("¿No tenés cuenta? Creá una")) {
                    model.mode = model.mode == .signUp ? .signIn : .signUp
                    model.errorMessage = nil
                }
                Spacer()
                if model.mode == .signIn {
                    Button(tr("Olvidé mi contraseña")) { model.go(.reset) }
                }
            }
            .buttonStyle(TextLinkPressStyle())
            .font(SettingsStyle.medium(13))
            .foregroundStyle(SlotsColor.textoSecundario)
            .modifier(TextHover())
            // El fondo del clic suma 12 pt a cada lado: se compensa para que el texto quede alineado con los campos.
            .padding(.horizontal, -12)
            .padding(.top, 2)
        }
        .onAppear { focus = .email }
    }

    // MARK: Restablecer contraseña

    private var resetForm: some View {
        Group {
            Spacer().frame(height: 28)
            eyebrow(tr("Restablecer contraseña"))
            title(tr("¿Cuál es tu email?"))
            bodyText(tr("Te mandamos un mail para que elijas una contraseña nueva."))
            field(tr("Email"), text: $model.email, secure: false, focus: .email)
                .padding(.top, 4)
            errorLine
            primaryButton(tr("Enviarme el mail")) { model.sendReset() }
        }
        .onAppear { focus = .email }
    }

    private var resetSent: some View {
        Group {
            Spacer().frame(height: 28)
            title(tr("Revisá tu mail"))
            bodyText(trf("Mandamos un mail a %@. Abrí el link para elegir una contraseña nueva. Si no te llega, fijate en spam.", model.email.trimmingCharacters(in: .whitespacesAndNewlines)))
            primaryButton(tr("Volver a entrar")) { model.mode = .signIn; model.go(.email) }
                .padding(.top, 4)
        }
    }

    // MARK: 4 · Listo

    private var done: some View {
        Group {
            Image(systemName: "checkmark")
                .font(.system(size: 20, weight: .semibold))
                .foregroundStyle(SlotsColor.accionTexto)
                .frame(width: 48, height: 48)
                .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(SlotsColor.accionFondo))
            title(model.mode == .signUp && model.account.profile?.provider == .email ? tr("Listo, ya tenés cuenta") : tr("Listo, ya estás adentro"))

            if let profile = model.account.profile {
                HStack(spacing: 12) {
                    ProfileAvatar(profile: profile, size: 40)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(profile.displayName ?? profile.email ?? tr("Cuenta de Slots"))
                            .font(SettingsStyle.medium(15))
                            .foregroundStyle(SlotsColor.textoPrincipal)
                            .lineLimit(1)
                        Text(trf("Conectada con %@", profile.provider.title))
                            .font(SettingsStyle.regular(13))
                            .foregroundStyle(SlotsColor.textoSecundario)
                    }
                    Spacer(minLength: 0)
                }
                .padding(14)
                .frame(maxWidth: .infinity)
                .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(SlotsColor.teclaFondo))
            }

            bodyText(tr("Podés cerrar sesión o eliminar tu cuenta cuando quieras desde Ajustes › Cuenta."))
            primaryButton(model.isFirstRun ? tr("Empezar a usar Slots") : tr("Listo")) { model.onFinish() }
                .padding(.top, 4)
        }
    }

    // MARK: Eliminar cuenta: confirmar contraseña

    private var confirmDelete: some View {
        Group {
            eyebrow(tr("Eliminar cuenta"))
            title(tr("Confirmá tu contraseña"))
            bodyText(tr("Por seguridad, escribí tu contraseña para eliminar tu cuenta. No se puede deshacer y tus slots en esta Mac no se tocan."))
            field(tr("Contraseña"), text: $model.password, secure: true, focus: .password)
                .padding(.top, 4)
            errorLine
            Button { model.confirmDelete() } label: {
                Text(tr("Eliminar cuenta"))
                    .font(SettingsStyle.medium(16))
                    .foregroundStyle(SlotsColor.oxido)
                    .frame(maxWidth: .infinity)
                    .frame(height: 52)
                    .background(Capsule(style: .continuous).fill(SlotsColor.teclaFondo))
                    .contentShape(Capsule())
            }
            .buttonStyle(TutorialPressStyle(scale: 0.95))
            .modifier(PillHover())
            primaryButton(tr("Cancelar")) { model.back() }
        }
        .onAppear { focus = .password }
    }

    // MARK: Confirmación genérica

    private var confirmCard: some View {
        let confirmation = model.confirmation
        let destructive = confirmation?.destructive ?? false
        return Group {
            title(confirmation?.title ?? "")
            bodyText(confirmation?.message ?? "")
            VStack(spacing: 8) {
                if destructive {
                    Button { model.performConfirmation() } label: {
                        Text(confirmation?.confirmTitle ?? tr("Aceptar"))
                            .font(SettingsStyle.medium(16))
                            .foregroundStyle(SlotsColor.oxido)
                            .frame(maxWidth: .infinity)
                            .frame(height: 52)
                            .background(Capsule(style: .continuous).fill(SlotsColor.teclaFondo))
                            .contentShape(Capsule())
                    }
                    .buttonStyle(TutorialPressStyle(scale: 0.95))
                    .modifier(PillHover())
                    primaryButton(tr("Cancelar")) { model.back() }
                } else {
                    primaryButton(confirmation?.confirmTitle ?? tr("Aceptar")) { model.performConfirmation() }
                    Button { model.back() } label: {
                        Text(tr("Cancelar"))
                            .font(SettingsStyle.medium(16))
                            .foregroundStyle(SlotsColor.textoPrincipal)
                            .frame(maxWidth: .infinity)
                            .frame(height: 52)
                            .background(Capsule(style: .continuous).fill(SlotsColor.teclaFondo))
                            .contentShape(Capsule())
                    }
                    .buttonStyle(TutorialPressStyle(scale: 0.95))
                    .modifier(PillHover())
                }
            }
            .padding(.top, 4)
        }
    }

    // MARK: Piezas

    private var backButton: some View {
        Button { model.back() } label: {
            Text("‹")
                .font(.system(size: 18, weight: .medium))
                .foregroundStyle(SlotsColor.textoPrincipal)
                .frame(width: 36, height: 36)
                .background(Circle().fill(SlotsColor.teclaFondo))
        }
        .buttonStyle(TutorialPressStyle(scale: 0.92))
        .modifier(PillHover())
    }

    private func eyebrow(_ text: String) -> some View {
        Text(text)
            .font(SettingsStyle.medium(12))
            .foregroundStyle(SlotsColor.textoSecundario)
    }

    private func title(_ text: String) -> some View {
        Text(text)
            .font(SettingsStyle.medium(30))
            .tracking(-1.05)
            .foregroundStyle(SlotsColor.textoPrincipal)
            .fixedSize(horizontal: false, vertical: true)
    }

    private func bodyText(_ text: String) -> some View {
        Text(text)
            .font(SettingsStyle.regular(15))
            .foregroundStyle(SlotsColor.textoTerciario)
            .lineSpacing(3)
            .fixedSize(horizontal: false, vertical: true)
    }

    @ViewBuilder
    private var errorLine: some View {
        if let message = model.errorMessage {
            Text(message)
                .font(SettingsStyle.regular(13))
                .foregroundStyle(SlotsColor.oxido)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private func primaryButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(SettingsStyle.medium(16))
                .foregroundStyle(SlotsColor.accionTexto)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(Capsule(style: .continuous).fill(SlotsColor.accionFondo))
                .contentShape(Capsule())
        }
        .buttonStyle(TutorialPressStyle(scale: 0.95))
        .modifier(PillHover())
    }

    private func field(_ placeholder: String, text: Binding<String>, secure: Bool, focus target: Field) -> some View {
        Group {
            if secure && !model.showPassword {
                SecureField("", text: text, prompt: Text(placeholder).foregroundStyle(SlotsColor.textoSecundario.opacity(0.6)))
            } else {
                TextField("", text: text, prompt: Text(placeholder).foregroundStyle(SlotsColor.textoSecundario.opacity(0.6)))
            }
        }
        .textFieldStyle(.plain)
        .font(SettingsStyle.regular(16))
        .foregroundStyle(SlotsColor.textoPrincipal)
        .focused($focus, equals: target)
        .onSubmit { target == .email && model.screen == .email ? (focus = .password) : submitFromKeyboard() }
        .padding(.leading, 16)
        .padding(.trailing, secure ? 6 : 16)
        .frame(height: 52)
        .overlay(alignment: .trailing) {
            if secure {
                Button {
                    model.showPassword.toggle()
                    focus = target
                } label: {
                    Image(systemName: model.showPassword ? "eye.slash" : "eye")
                        .font(.system(size: 15, weight: .medium))
                        .foregroundStyle(SlotsColor.textoSecundario)
                        .frame(width: 40, height: 40)
                        .contentShape(Rectangle())
                }
                .buttonStyle(TutorialPressStyle(scale: 0.88))
                .padding(.trailing, 6)
                .help(model.showPassword ? tr("Ocultar contraseña") : tr("Mostrar contraseña"))
            }
        }
        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(focus == target ? SlotsColor.tarjeta : SettingsStyle.campo))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .strokeBorder(
                    focus == target ? SlotsColor.naranja : (hoveredField == target ? Color.slotsDynamic(light: 0xCFC8C0, dark: 0x6B665F) : SettingsStyle.borde),
                    lineWidth: focus == target ? 2 : 1
                )
        )
        .onHover { hoveredField = $0 ? target : (hoveredField == target ? nil : hoveredField) }
        .animation(.easeOut(duration: 0.14), value: focus)
        .animation(.easeOut(duration: 0.14), value: hoveredField)
    }

    private func submitFromKeyboard() {
        switch model.screen {
        case .reset: model.sendReset()
        case .confirmDelete: model.confirmDelete()
        default: model.submitEmail()
        }
    }
}

/// Clic en un texto: aparece una pastilla de fondo y se achica, así se nota aunque no tenga forma de botón.
private struct TextLinkPressStyle: ButtonStyle {
    var forced = false

    func makeBody(configuration: Configuration) -> some View {
        let pressed = configuration.isPressed || forced
        return configuration.label
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(Capsule(style: .continuous).fill(SlotsColor.textoPrincipal.opacity(pressed ? 0.16 : 0)))
            .scaleEffect(pressed ? 0.9 : 1)
            .animation(
                pressed ? .easeOut(duration: 0.07) : .spring(response: 0.3, dampingFraction: 0.6),
                value: pressed
            )
            .contentShape(Capsule())
    }
}

/// Al pasar el mouse: solo la sombra cálida del resto de la app (sin zoom).
private struct PillHover: ViewModifier {
    @State private var hovering = false

    func body(content: Content) -> some View {
        content
            .slotsHoverLift(hovering, scales: false)
            .onHover { hovering = $0 }
            .animation(.spring(response: 0.28, dampingFraction: 0.86), value: hovering)
    }
}

/// Texto que se aclara al pasar el mouse.
private struct TextHover: ViewModifier {
    @State private var hovering = false

    func body(content: Content) -> some View {
        content
            .opacity(hovering ? 1 : 0.75)
            .onHover { hovering = $0 }
            .animation(.easeOut(duration: 0.14), value: hovering)
    }
}


/// Círculo con la foto local o, si no hay, la inicial sobre naranja.
struct ProfileAvatar: View {
    let profile: AccountService.Profile
    var size: CGFloat = 40
    private let photos = ProfilePhotoStore.shared

    var body: some View {
        Group {
            if let image = photos.image {
                Image(nsImage: image).resizable().scaledToFill()
            } else {
                Text(profile.initial)
                    .font(SettingsStyle.semibold(size * 0.4))
                    .foregroundStyle(.white)
                    .frame(width: size, height: size)
                    .background(SlotsColor.naranja)
            }
        }
        .frame(width: size, height: size)
        .clipShape(Circle())
    }
}
