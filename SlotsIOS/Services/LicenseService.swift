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
    static let offlineTolerance: TimeInterval = 14 * 86_400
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
        var checkedAt: Double
    }

    private struct Response: Decodable {
        let status: Status
        let until: Double?
        let devices: [LicenseDevice]
        let now: Double
    }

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
    var status: Status? { snapshot?.status }

    /// ¿Puede usar la app? Sin sistema activo, siempre sí.
    var hasAccess: Bool {
        guard LicenseConfig.isEnforced else { return true }
        guard account?.isSignedIn == true, let snapshot, !offlineExpired else { return false }
        switch snapshot.status {
        case .trial, .active, .grace, .free: return true
        case .expired: return hasLocalSubscription
        case .deviceLimit, .needsVerification: return false
        }
    }

    /// Hay que mostrar la pantalla de bloqueo.
    var isBlocked: Bool { LicenseConfig.isEnforced && account?.isSignedIn == true && !hasAccess && !isChecking }

    func start(account: AccountService) {
        self.account = account
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("-slotsFakeAccount") {
            let now = Date().timeIntervalSince1970
            snapshot = Snapshot(uid: "demo", status: .trial, until: (now + 25 * 86_400) * 1000,
                                devices: [LicenseDevice(id: "demo-1", name: "iPhone de Gian", lastSeen: now, current: true)], checkedAt: now)
            return
        }
        #endif
        loadCache()
    }

    /// Se llama al abrir la app, al volver a primer plano y al iniciar sesión.
    func refreshIfNeeded(force: Bool = false) {
        guard account?.isSignedIn == true else { snapshot = nil; return }
        if !force, let snapshot, snapshot.uid == account?.profile?.uid,
           Date().timeIntervalSince1970 - snapshot.checkedAt < LicenseConfig.revalidateAfter { return }
        Task { await check() }
    }

    func check(removing deviceId: String? = nil) async {
        guard let user = Auth.auth().currentUser else { return }
        isChecking = true
        lastError = nil
        defer { isChecking = false }
        do {
            let token = try await user.getIDToken()
            var request = URLRequest(url: LicenseConfig.endpoint)
            request.httpMethod = "POST"
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            var body: [String: Any] = [
                "action": deviceId == nil ? "check" : "removeDevice",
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
            snapshot = Snapshot(uid: user.uid, status: decoded.status, until: decoded.until, devices: decoded.devices, checkedAt: Date().timeIntervalSince1970)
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
        snapshot = cached
        applyOfflineRule()
    }

    private func saveCache() {
        guard let snapshot, let data = try? JSONEncoder().encode(snapshot) else { return }
        try? data.write(to: Self.cacheURL, options: .atomic)
    }

    private func applyOfflineRule() {
        guard let snapshot else { return }
        offlineExpired = Date().timeIntervalSince1970 - snapshot.checkedAt > LicenseConfig.offlineTolerance
    }

    /// Identificador de este iPhone para contar dispositivos. Vive en el Llavero: sobrevive a desinstalar y reinstalar
    /// (no se copia a otro teléfono). Si ya había uno en UserDefaults (versiones anteriores), se conserva para no duplicar el dispositivo.
    static var deviceId: String {
        let legacyKey = "slots.deviceId"
        if let id = DeviceKeychain.read() {
            return id
        }
        let id = UserDefaults.standard.string(forKey: legacyKey) ?? UUID().uuidString
        DeviceKeychain.write(id)
        return id
    }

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
