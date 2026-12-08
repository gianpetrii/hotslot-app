import AuthenticationServices
import CryptoKit
import FirebaseAuth
import FirebaseCore
import GoogleSignIn
import UIKit

/// Cuenta de Slots (Firebase Auth): Apple, Google o email con contraseña.
/// Mismo proyecto y mismas reglas que el Mac. Guarda solo email, proveedor e identificador.
@MainActor @Observable
final class AccountService: NSObject {
    enum Provider: String {
        case apple, google, email

        var title: String {
            switch self {
            case .apple: tr("Apple")
            case .google: tr("Google")
            case .email: tr("email")
            }
        }
    }

    struct Profile: Equatable {
        let uid: String
        let email: String?
        let provider: Provider
        var displayName: String?
        var emailVerified: Bool
        var createdAt: Date?

        var initial: String {
            let base = (displayName?.isEmpty == false ? displayName : email) ?? "S"
            return base.first.map { String($0).uppercased() } ?? "S"
        }
    }

    /// Mensaje corto para mostrar a la persona (nunca el error técnico). Vacío = cancelado.
    struct Failure: Error {
        let message: String
    }

    private(set) var profile: Profile?
    private(set) var isConfigured = false
    /// Avisa cuando cambia la sesión (inicio, cierre, nombre).
    var onChange: (() -> Void)?

    private var listener: AuthStateDidChangeListenerHandle?
    private var appleContinuation: CheckedContinuation<ASAuthorization, Error>?

    var isSignedIn: Bool { profile != nil }

    /// Se llama una vez al arrancar la app.
    func start() {
        guard !isConfigured else { return }
        #if DEBUG
        // Capturas y pruebas visuales sin iniciar sesión de verdad: `-slotsFakeAccount`.
        if ProcessInfo.processInfo.arguments.contains("-slotsFakeAccount") {
            profile = Profile(uid: "demo", email: "demo@slots.app", provider: .google, displayName: "Gian Demo", emailVerified: true, createdAt: Date())
            isConfigured = true
            return
        }
        #endif
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        FirebaseApp.configure()
        isConfigured = true
        listener = Auth.auth().addStateDidChangeListener { [weak self] _, user in
            Task { @MainActor in
                self?.profile = user.flatMap(Self.makeProfile)
                self?.onChange?()
            }
        }
        profile = Auth.auth().currentUser.flatMap(Self.makeProfile)
    }

    private static func makeProfile(_ user: User) -> Profile {
        let id = user.providerData.first?.providerID
        let provider: Provider = switch id {
        case "apple.com": .apple
        case "google.com": .google
        default: .email
        }
        let name = user.displayName?.trimmingCharacters(in: .whitespacesAndNewlines)
        return Profile(
            uid: user.uid,
            email: user.email ?? user.providerData.first?.email,
            provider: provider,
            displayName: (name?.isEmpty == false) ? name : nil,
            emailVerified: user.isEmailVerified,
            createdAt: user.metadata.creationDate
        )
    }

    /// Nombre y apellido: se guardan en Firebase Auth, junto al resto de la cuenta.
    func updateDisplayName(_ name: String) async throws {
        guard let user = Auth.auth().currentUser else { return }
        let change = user.createProfileChangeRequest()
        change.displayName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        do {
            try await change.commitChanges()
            profile = Self.makeProfile(user)
        } catch {
            throw Self.failure(from: error)
        }
    }

    /// Vuelve a mandar el mail de confirmación (cuentas con email y contraseña).
    func resendVerification() async throws {
        do { try await Auth.auth().currentUser?.sendEmailVerification() } catch { throw Self.failure(from: error) }
    }

    /// Actualiza «email verificado» y renueva el token para que el servidor lo vea.
    func reloadUser() async {
        guard let user = Auth.auth().currentUser else { return }
        try? await user.reload()
        _ = try? await user.getIDTokenResult(forcingRefresh: true)
        profile = Self.makeProfile(user)
    }

    // MARK: - Email

    func signUp(email: String, password: String) async throws {
        do {
            let result = try await Auth.auth().createUser(withEmail: email, password: password)
            try? await result.user.sendEmailVerification()
        } catch {
            throw Self.failure(from: error)
        }
    }

    func signIn(email: String, password: String) async throws {
        do {
            try await Auth.auth().signIn(withEmail: email, password: password)
        } catch {
            throw Self.failure(from: error)
        }
    }

    func sendPasswordReset(email: String) async throws {
        do {
            try await Auth.auth().sendPasswordReset(withEmail: email)
        } catch {
            throw Self.failure(from: error)
        }
    }

    // MARK: - Google

    func signInWithGoogle() async throws {
        let credential = try await googleCredential()
        do {
            try await Auth.auth().signIn(with: credential)
        } catch {
            throw Self.failure(from: error)
        }
    }

    private func googleCredential() async throws -> AuthCredential {
        guard let clientID = FirebaseApp.app()?.options.clientID, let presenter = Self.topViewController() else {
            throw Failure(message: tr("No se pudo abrir el inicio de sesión de Google."))
        }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        do {
            let result = try await GIDSignIn.sharedInstance.signIn(withPresenting: presenter)
            guard let idToken = result.user.idToken?.tokenString else {
                throw Failure(message: tr("Google no devolvió la identidad. Probá de nuevo."))
            }
            return GoogleAuthProvider.credential(withIDToken: idToken, accessToken: result.user.accessToken.tokenString)
        } catch let error as Failure {
            throw error
        } catch {
            throw Self.failure(from: error)
        }
    }

    // MARK: - Apple

    func signInWithApple() async throws {
        let (credential, _) = try await appleCredential()
        do {
            try await Auth.auth().signIn(with: credential)
        } catch {
            throw Self.failure(from: error)
        }
    }

    private func appleCredential() async throws -> (AuthCredential, String?) {
        let nonce = Self.randomNonce()
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.email]
        request.nonce = Self.sha256(nonce)

        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = self

        let authorization: ASAuthorization
        do {
            authorization = try await withCheckedThrowingContinuation { continuation in
                appleContinuation = continuation
                controller.performRequests()
            }
        } catch {
            throw Self.failure(from: error)
        }

        guard let apple = authorization.credential as? ASAuthorizationAppleIDCredential,
              let tokenData = apple.identityToken,
              let idToken = String(data: tokenData, encoding: .utf8) else {
            throw Failure(message: tr("Apple no devolvió la identidad. Probá de nuevo."))
        }
        let code = apple.authorizationCode.flatMap { String(data: $0, encoding: .utf8) }
        let credential = OAuthProvider.appleCredential(withIDToken: idToken, rawNonce: nonce, fullName: nil)
        return (credential, code)
    }

    // MARK: - Cerrar sesión y eliminar

    func signOut() {
        try? Auth.auth().signOut()
        GIDSignIn.sharedInstance.signOut()
    }

    /// Elimina la cuenta. Pide volver a identificarse (Firebase lo exige) y, con Apple, revoca el permiso.
    func deleteAccount(password: String?) async throws {
        guard let user = Auth.auth().currentUser, let profile else { return }
        do {
            switch profile.provider {
            case .apple:
                let (credential, code) = try await appleCredential()
                try await user.reauthenticate(with: credential)
                if let code { try await Auth.auth().revokeToken(withAuthorizationCode: code) }
            case .google:
                let credential = try await googleCredential()
                try await user.reauthenticate(with: credential)
            case .email:
                guard let email = profile.email, let password, !password.isEmpty else {
                    throw Failure(message: tr("Escribí tu contraseña para confirmar."))
                }
                try await user.reauthenticate(with: EmailAuthProvider.credential(withEmail: email, password: password))
            }
            try await user.delete()
            GIDSignIn.sharedInstance.signOut()
        } catch let error as Failure {
            throw error
        } catch {
            throw Self.failure(from: error)
        }
    }

    // MARK: - Errores

    private static func failure(from error: Error) -> Failure {
        if let apple = error as? ASAuthorizationError, apple.code == .canceled {
            return Failure(message: "")
        }
        let ns = error as NSError
        if ns.domain == kGIDSignInErrorDomain, ns.code == GIDSignInError.canceled.rawValue {
            return Failure(message: "")
        }
        guard ns.domain == AuthErrorDomain, let code = AuthErrorCode(rawValue: ns.code) else {
            return Failure(message: tr("No se pudo completar. Probá de nuevo."))
        }
        switch code {
        case .invalidEmail: return Failure(message: tr("Revisá el email."))
        case .wrongPassword, .invalidCredential, .userNotFound:
            return Failure(message: tr("Email o contraseña incorrectos."))
        case .emailAlreadyInUse: return Failure(message: tr("Ya hay una cuenta con ese email. Probá iniciar sesión."))
        case .weakPassword: return Failure(message: tr("La contraseña es muy corta: usá al menos 6 caracteres."))
        case .networkError: return Failure(message: tr("No hay conexión. Probá de nuevo en un rato."))
        case .tooManyRequests: return Failure(message: tr("Demasiados intentos. Esperá un momento y probá de nuevo."))
        case .requiresRecentLogin: return Failure(message: tr("Por seguridad, volvé a iniciar sesión y probá de nuevo."))
        default: return Failure(message: tr("No se pudo completar. Probá de nuevo."))
        }
    }

    // MARK: - Utilidades

    /// Pantalla visible más arriba: desde ahí se presentan los inicios de sesión de Google y Apple.
    private static func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first { $0.activationState == .foregroundActive }
        var top = scene?.keyWindow?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }

    private static func randomNonce(length: Int = 32) -> String {
        let charset = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVXYZabcdefghijklmnopqrstuvwxyz-._")
        var result = ""
        while result.count < length {
            var byte: UInt8 = 0
            guard SecRandomCopyBytes(kSecRandomDefault, 1, &byte) == errSecSuccess else { continue }
            if byte < charset.count { result.append(charset[Int(byte)]) }
        }
        return result
    }

    private static func sha256(_ input: String) -> String {
        SHA256.hash(data: Data(input.utf8)).map { String(format: "%02x", $0) }.joined()
    }
}

extension AccountService: ASAuthorizationControllerDelegate, ASAuthorizationControllerPresentationContextProviding {
    nonisolated func authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization authorization: ASAuthorization) {
        Task { @MainActor in
            appleContinuation?.resume(returning: authorization)
            appleContinuation = nil
        }
    }

    nonisolated func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        Task { @MainActor in
            appleContinuation?.resume(throwing: error)
            appleContinuation = nil
        }
    }

    nonisolated func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        MainActor.assumeIsolated { Self.topViewController()?.view.window ?? ASPresentationAnchor() }
    }
}
