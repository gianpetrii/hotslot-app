import AppKit
import FirebaseAuth

/// Ajustes del sistema de licencia.
enum LicenseConfig {
    /// Mientras el backend no esté desplegado y probado, la app no bloquea a nadie.
    static let isEnforced = false
    static let endpoint = URL(string: "https://us-central1-slots-app-65932.cloudfunctions.net/license")!
    /// El servidor crea la sesión de pago (Polar) ligada a la cuenta y devuelve la URL.
    static let checkoutEndpoint = URL(string: "https://us-central1-slots-app-65932.cloudfunctions.net/checkout")!
    /// Portal de cliente de Polar: cancelar, cambiar tarjeta, facturas.
    static let portalEndpoint = URL(string: "https://us-central1-slots-app-65932.cloudfunctions.net/portal")!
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

    private weak var account: AccountService?
    var onChange: (() -> Void)?
    private var timer: Timer?
    private var activationObserver: NSObjectProtocol?
    /// Se abrió el pago en el navegador: al volver a la app se revalida hasta ver la suscripción.
    private var awaitingPayment = false

    var status: Status? { snapshot?.status }

    /// ¿Puede usar la app? Sin sistema activo, siempre sí.
    var hasAccess: Bool {
        guard LicenseConfig.isEnforced else { return true }
        guard account?.isSignedIn == true, let snapshot, !offlineExpired else { return false }
        switch snapshot.status {
        case .trial, .active, .grace, .free: return true
        case .expired, .deviceLimit, .needsVerification: return false
        }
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
        activationObserver = NotificationCenter.default.addObserver(
            forName: NSApplication.didBecomeActiveNotification, object: nil, queue: .main
        ) { [weak self] _ in
            Task { @MainActor in
                guard let self, self.awaitingPayment else { return }
                await self.check()
            }
        }
    }

    /// Pide al servidor una URL de Polar (pago o portal) para la cuenta actual.
    func polarURL(endpoint: URL, isPurchase: Bool) async -> URL? {
        guard let user = Auth.auth().currentUser else { return nil }
        lastError = nil
        do {
            let token = try await user.getIDToken()
            var request = URLRequest(url: endpoint)
            request.httpMethod = "POST"
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = Data("{}".utf8)
            request.timeoutInterval = 15
            let (data, response) = try await URLSession.shared.data(for: request)
            let code = (response as? HTTPURLResponse)?.statusCode ?? 0
            if code == 200,
               let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
               let string = object["url"] as? String, let url = URL(string: string) {
                if isPurchase { awaitingPayment = true }
                return url
            }
            lastError = code == 404 ? tr("Todavía no tenés una suscripción para gestionar.")
                : code == 403 ? tr("Confirmá tu email para usar Slots.")
                : tr("No pudimos abrir el pago. Probá de nuevo.")
        } catch {
            lastError = tr("No hay conexión. Probá de nuevo.")
        }
        return nil
    }

    /// Se llama al abrir la app, al iniciar sesión y cada tanto.
    func refreshIfNeeded(force: Bool = false) {
        guard LicenseConfig.isEnforced, account?.isSignedIn == true else {
            if account?.isSignedIn != true { snapshot = nil }
            return
        }
        if !force, let snapshot, snapshot.uid == account?.profile?.uid,
           Date().timeIntervalSince1970 - snapshot.checkedAt < LicenseConfig.revalidateAfter { return }
        Task { await check() }
    }

    func check(removing deviceId: String? = nil) async {
        guard let user = Auth.auth().currentUser else { return }
        isChecking = true
        lastError = nil
        defer { isChecking = false; onChange?() }
        do {
            let token = try await user.getIDToken()
            var request = URLRequest(url: LicenseConfig.endpoint)
            request.httpMethod = "POST"
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            var body: [String: Any] = [
                "action": deviceId == nil ? "check" : "removeDevice",
                "deviceId": Self.deviceId,
                "deviceName": Host.current().localizedName ?? "Mac",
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
            snapshot = Snapshot(uid: user.uid, status: decoded.status, until: decoded.until, devices: decoded.devices, checkedAt: Date().timeIntervalSince1970)
            offlineExpired = false
            if decoded.status == .active || decoded.status == .grace { awaitingPayment = false }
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

    /// Identificador de esta instalación (para contar dispositivos).
    static var deviceId: String {
        let key = "slots.deviceId"
        if let id = UserDefaults.standard.string(forKey: key) { return id }
        let id = UUID().uuidString
        UserDefaults.standard.set(id, forKey: key)
        return id
    }
}
