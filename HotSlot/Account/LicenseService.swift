import AppKit
import CryptoKit
import FirebaseAuth
import IOKit

/// Ajustes del sistema de licencia.
enum LicenseConfig {
    /// Con la licencia encendida: login obligatorio, 30 días de prueba y después suscripción.
    static let isEnforced = true
    static let endpoint = URL(string: "https://us-central1-slots-app-65932.cloudfunctions.net/license")!
    /// Checkout de la suscripción anual (Polar, producción).
    static let checkoutURL: URL? = URL(string: "https://buy.polar.sh/polar_cl_tLGdnyjr8xA1tuic0FD2pnW91HJvHFvx5VAwq3ZUWFy")
    static let revalidateAfter: TimeInterval = 7 * 86_400
    static let offlineTolerance: TimeInterval = 14 * 86_400
}

struct LicenseDevice: Codable, Equatable, Identifiable {
    let id: String
    let name: String
    let lastSeen: Double
    let current: Bool
}

/// Acceso de la cuenta: lo decide el servidor (hora del servidor, no la de la Mac).
@MainActor @Observable
final class LicenseService {
    enum Status: String, Codable {
        case trial, active, grace, free
        case expired, deviceLimit, needsVerification
    }

    struct Snapshot: Codable, Equatable {
        var uid: String
        var status: Status
        var until: Double?
        var devices: [LicenseDevice]
        /// Comprobante firmado por el servidor: lo que de verdad vale. El resto es para mostrar.
        var proof: LicenseProof

        /// Hora del servidor (segundos) en la última verificación.
        var checkedAt: Double { proof.now / 1000 }
    }

    private struct Response: Decodable {
        let status: Status
        let until: Double?
        let devices: [LicenseDevice]
        let now: Double
        let uid: String
        let nonce: String
        let sig: String
    }

    let verifier: LicenseVerifier
    init(verifier: LicenseVerifier = .production) { self.verifier = verifier }

    private(set) var snapshot: Snapshot?
    private(set) var isChecking = false
    private(set) var lastError: String?
    /// Sin red y con la última verificación demasiado vieja.
    private(set) var offlineExpired = false
    /// El comprobante no es válido (caché adulterado, otra cuenta, reloj atrasado…): hay que volver a verificar con el servidor.
    private(set) var invalidProof = false

    private weak var account: AccountService?
    var onChange: (() -> Void)?
    private var timer: Timer?

    var status: Status? { snapshot.flatMap { Status(rawValue: $0.proof.status) } }

    /// ¿Puede usar la app? Sin sistema activo, siempre sí.
    var hasAccess: Bool {
        guard LicenseConfig.isEnforced else { return true }
        guard account?.isSignedIn == true, let snapshot, let uid = account?.profile?.uid else { return false }
        return verifier.verdict(for: snapshot.proof, uid: uid, deviceId: Self.deviceId) == .allowed
    }

    /// Hay que mostrar la tarjeta de bloqueo (no depende de que haya sesión).
    var isBlocked: Bool { LicenseConfig.isEnforced && !hasAccess && !isChecking }

    func start(account: AccountService) {
        self.account = account
        timer?.invalidate()
        timer = Timer.scheduledTimer(withTimeInterval: 6 * 3600, repeats: true) { [weak self] _ in
            Task { @MainActor in self?.refreshIfNeeded() }
        }
        loadCache()
    }

    /// Se llama al abrir la app, al iniciar sesión y cada tanto.
    func refreshIfNeeded(force: Bool = false) {
        guard LicenseConfig.isEnforced, account?.isSignedIn == true else {
            if account?.isSignedIn != true { snapshot = nil }
            return
        }
        // Solo se omite la consulta si el comprobante es válido y reciente (según la hora del servidor, no la de la Mac).
        if !force, let snapshot, snapshot.uid == account?.profile?.uid, hasAccess,
           Date().timeIntervalSince1970 - snapshot.checkedAt < LicenseConfig.revalidateAfter,
           Date().timeIntervalSince1970 >= snapshot.checkedAt { return }
        // Se marca antes de lanzar la tarea: si no, la app dibuja la tarjeta de bloqueo mientras la consulta todavía no empezó.
        isChecking = true
        Task { await check() }
    }

    func check(removing deviceId: String? = nil) async {
        guard let user = Auth.auth().currentUser else {
            isChecking = false
            return
        }
        isChecking = true
        lastError = nil
        defer { isChecking = false; onChange?() }
        do {
            let token = try await user.getIDToken()
            var request = URLRequest(url: LicenseConfig.endpoint)
            request.httpMethod = "POST"
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            let nonce = UUID().uuidString
            var body: [String: Any] = [
                "action": deviceId == nil ? "check" : "removeDevice",
                "nonce": nonce,
                "deviceId": Self.deviceId,
                "deviceName": Host.current().localizedName ?? "Mac",
                "hardwareId": Self.hardwareId,
            ]
            if let deviceId { body["removeId"] = deviceId }
            request.httpBody = try JSONSerialization.data(withJSONObject: body)
            request.timeoutInterval = 15
            let (data, response) = try await URLSession.shared.data(for: request)
            guard (response as? HTTPURLResponse)?.statusCode == 200 else {
                lastError = tr("No pudimos verificar tu cuenta. Probá de nuevo.")
                applyOfflineRule()
                return
            }
            let decoded = try JSONDecoder().decode(Response.self, from: data)
            let proof = LicenseProof(uid: decoded.uid, deviceId: Self.deviceId, status: decoded.status.rawValue, until: decoded.until ?? 0, now: decoded.now, nonce: decoded.nonce, sig: decoded.sig)
            // La respuesta tiene que ser de esta cuenta, de esta consulta y estar bien firmada: si no, no se usa.
            guard decoded.nonce == nonce, verifier.isSignatureValid(proof), decoded.uid == user.uid else {
                lastError = tr("No pudimos verificar tu cuenta. Probá de nuevo.")
                invalidProof = true
                applyOfflineRule()
                return
            }
            snapshot = Snapshot(uid: user.uid, status: decoded.status, until: decoded.until, devices: decoded.devices, proof: proof)
            offlineExpired = false
            invalidProof = false
            saveCache()
        } catch {
            lastError = tr("No hay conexión. Probá de nuevo.")
            applyOfflineRule()
        }
    }

    func signedOut() {
        snapshot = nil
        offlineExpired = false
        invalidProof = false
        try? FileManager.default.removeItem(at: Self.cacheURL)
    }

    // MARK: Caché (tolerancia sin conexión)

    private static var cacheURL: URL { AppSupportDirectory.root.appendingPathComponent("license-cache.json") }

    private func loadCache() {
        guard let data = try? Data(contentsOf: Self.cacheURL),
              let cached = try? JSONDecoder().decode(Snapshot.self, from: data),
              cached.uid == account?.profile?.uid else { return }
        // Un caché editado a mano (o de una versión sin firma) se descarta: no hay acceso hasta verificar con el servidor.
        guard verifier.isSignatureValid(cached.proof), cached.proof.uid == cached.uid else {
            try? FileManager.default.removeItem(at: Self.cacheURL)
            invalidProof = true
            return
        }
        snapshot = cached
        applyOfflineRule()
    }

    private func saveCache() {
        guard let snapshot, let data = try? JSONEncoder().encode(snapshot) else { return }
        try? data.write(to: Self.cacheURL, options: .atomic)
    }

    private func applyOfflineRule() {
        guard let snapshot else { return }
        // «Sin conexión demasiado tiempo» o reloj atrasado respecto de la última hora firmada por el servidor.
        let verdict = verifier.verdict(for: snapshot.proof, uid: snapshot.uid, deviceId: Self.deviceId)
        offlineExpired = verdict == .denied(.offlineExpired) || verdict == .denied(.clockBehind)
    }

    /// Identificador de esta instalación (para contar dispositivos).
    static var deviceId: String {
        let key = "slots.deviceId"
        if let id = UserDefaults.standard.string(forKey: key) { return id }
        let id = UUID().uuidString
        UserDefaults.standard.set(id, forKey: key)
        return id
    }

    /// Huella de este Mac, que sobrevive a reinstalar la app. Va con hash: el servidor nunca ve el identificador real.
    /// Sirve para que la prueba de 30 días no se repita creando cuentas nuevas en el mismo Mac.
    static var hardwareId: String? {
        let service = IOServiceGetMatchingService(kIOMainPortDefault, IOServiceMatching("IOPlatformExpertDevice"))
        guard service != 0 else { return nil }
        defer { IOObjectRelease(service) }
        guard let raw = IORegistryEntryCreateCFProperty(service, "IOPlatformUUID" as CFString, kCFAllocatorDefault, 0)?.takeRetainedValue() as? String else { return nil }
        let digest = SHA256.hash(data: Data(("slots-hw-v1:" + raw).utf8))
        return digest.map { String(format: "%02x", $0) }.joined()
    }
}
