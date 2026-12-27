import CryptoKit
import FirebaseAuth
import Security
import UIKit

/// Ajustes del sistema de licencia (mismo contrato que el Mac: `shared/api/license.md`).
enum LicenseConfig {
    /// En producción el bloqueo está siempre activo. En Debug se prueba con el interruptor de Ajustes › Cuenta.
    static var isEnforced: Bool {
        #if DEBUG
        UserDefaults.standard.bool(forKey: "slotsEnforceLicense")
        #else
        true
        #endif
    }
    static let endpoint = URL(string: "https://us-central1-slots-app-65932.cloudfunctions.net/license")!
    static let revalidateAfter: TimeInterval = 7 * 86_400
}

struct LicenseDevice: Codable, Equatable, Identifiable {
    let id: String
    let name: String
    let lastSeen: Double
    let current: Bool
}

/// Acceso de la cuenta: lo decide el servidor (hora del servidor, no la del iPhone).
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

    /// La verificación de la firma es la misma que la del Mac (`HotSlot/Account/LicenseVerifier.swift`).
    private let verifier: LicenseVerifier
    init(verifier: LicenseVerifier = .production) { self.verifier = verifier }

    private(set) var snapshot: Snapshot?
    private(set) var isChecking = false
    private(set) var lastError: String?
    /// Sin red y con la última verificación demasiado vieja.
    private(set) var offlineExpired = false

    /// Suscripción vigente de StoreKit en este iPhone: vale aunque el servidor todavía no la haya registrado.
    var hasLocalSubscription = false
    /// Transacción firmada por Apple, para que el servidor la registre (y valga en el Mac).
    var signedTransaction: String?

    private weak var account: AccountService?
    var status: Status? { snapshot.flatMap { Status(rawValue: $0.proof.status) } }

    /// ¿Puede usar la app? Sin sistema activo, siempre sí.
    var hasAccess: Bool {
        guard LicenseConfig.isEnforced else { return true }
        guard account?.isSignedIn == true, let snapshot, let uid = account?.profile?.uid else { return false }
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("-slotsFakeAccount") { return true }
        #endif
        switch verifier.verdict(for: snapshot.proof, uid: uid, deviceId: Self.deviceId) {
        case .allowed: return true
        // El servidor todavía no registró la compra hecha en este iPhone: vale la de StoreKit.
        case .denied(.noAccessStatus): return status == .expired && hasLocalSubscription
        case .denied: return false
        }
    }

    /// Hay que mostrar la pantalla de bloqueo.
    var isBlocked: Bool { LicenseConfig.isEnforced && account?.isSignedIn == true && !hasAccess && !isChecking }

    func start(account: AccountService) {
        self.account = account
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("-slotsFakeAccount") {
            let now = Date().timeIntervalSince1970
            let until = (now + 25 * 86_400) * 1000
            snapshot = Snapshot(uid: "demo", status: .trial, until: until,
                                devices: [LicenseDevice(id: "demo-1", name: "iPhone de Gian", lastSeen: now, current: true)],
                                proof: LicenseProof(uid: "demo", deviceId: "demo-1", status: "trial", until: until, now: now * 1000, nonce: "", sig: ""))
            return
        }
        #endif
        loadCache()
    }

    /// Se llama al abrir la app, al volver a primer plano y al iniciar sesión.
    func refreshIfNeeded(force: Bool = false) {
        guard account?.isSignedIn == true else { snapshot = nil; return }
        // Solo se omite la consulta si el comprobante da acceso y es reciente según la hora del servidor.
        if !force, let snapshot, snapshot.uid == account?.profile?.uid, hasAccess,
           Date().timeIntervalSince1970 - snapshot.checkedAt < LicenseConfig.revalidateAfter,
           Date().timeIntervalSince1970 >= snapshot.checkedAt { return }
        // Se marca antes de lanzar la tarea para no dibujar el bloqueo mientras la consulta no empezó.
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
        defer { isChecking = false }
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
                "deviceName": UIDevice.current.name,
                "hardwareId": Self.hardwareId,
            ]
            if let deviceId { body["removeId"] = deviceId }
            if let signedTransaction { body["appleTransaction"] = signedTransaction }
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
            guard decoded.nonce == nonce, decoded.uid == user.uid, verifier.isSignatureValid(proof) else {
                lastError = tr("No pudimos verificar tu cuenta. Probá de nuevo.")
                applyOfflineRule()
                return
            }
            snapshot = Snapshot(uid: user.uid, status: decoded.status, until: decoded.until, devices: decoded.devices, proof: proof)
            offlineExpired = false
            saveCache()
        } catch {
            lastError = tr("No hay conexión. Probá de nuevo.")
            applyOfflineRule()
        }
    }

    func signedOut() {
        snapshot = nil
        offlineExpired = false
        try? FileManager.default.removeItem(at: Self.cacheURL)
    }

    // MARK: Caché (tolerancia sin conexión)

    private static var cacheURL: URL { AppSupportDirectory.root.appendingPathComponent("license-cache.json") }

    private func loadCache() {
        guard let data = try? Data(contentsOf: Self.cacheURL),
              let cached = try? JSONDecoder().decode(Snapshot.self, from: data),
              cached.uid == account?.profile?.uid else { return }
        // Un caché editado (o de una versión sin firma, que ni decodifica) no da acceso: hay que verificar con el servidor.
        guard verifier.isSignatureValid(cached.proof), cached.proof.uid == cached.uid else {
            try? FileManager.default.removeItem(at: Self.cacheURL)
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
        // Demasiado tiempo sin conexión, o reloj atrasado respecto de la última hora firmada.
        let verdict = verifier.verdict(for: snapshot.proof, uid: snapshot.uid, deviceId: Self.deviceId)
        offlineExpired = verdict == .denied(.offlineExpired) || verdict == .denied(.clockBehind)
    }

    /// Identificador de este iPhone para contar dispositivos. Vive en el Llavero: sobrevive a desinstalar y reinstalar
    /// (no se copia a otro teléfono). Si ya había uno en UserDefaults (versiones anteriores), se conserva para no duplicar el dispositivo.
    static let deviceId: String = {
        let legacyKey = "slots.deviceId"
        if let id = DeviceKeychain.read() {
            return id
        }
        let id = UserDefaults.standard.string(forKey: legacyKey) ?? UUID().uuidString
        DeviceKeychain.write(id)
        return id
    }()

    /// Hash del identificador anterior, con el formato del contrato (`shared/api/license.md`). El servidor lo usa para que
    /// crear cuentas nuevas o reinstalar no reinicie la prueba de 30 días.
    static var hardwareId: String {
        let digest = SHA256.hash(data: Data("slots-hw-v1:ios:\(deviceId)".utf8))
        return digest.map { String(format: "%02x", $0) }.joined()
    }
}

/// Guarda el identificador del dispositivo en el Llavero (solo este teléfono, disponible tras el primer desbloqueo).
private enum DeviceKeychain {
    private static let service = "com.hotslot.app.device"
    private static let account = "deviceId"

    private static var query: [String: Any] {
        [kSecClass as String: kSecClassGenericPassword,
         kSecAttrService as String: service,
         kSecAttrAccount as String: account]
    }

    static func read() -> String? {
        var q = query
        q[kSecReturnData as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: AnyObject?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess, let data = out as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    static func write(_ value: String) {
        var q = query
        q[kSecValueData as String] = Data(value.utf8)
        q[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(q as CFDictionary, nil)
    }
}
