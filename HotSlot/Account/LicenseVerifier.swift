import CryptoKit
import Foundation

/// Comprobante firmado por el servidor (Ed25519). Sin una firma válida, el estado de la licencia no vale:
/// editar el caché, repetir una respuesta vieja o inventar un servidor no da acceso.
struct LicenseProof: Codable, Equatable {
    var uid: String
    var deviceId: String
    var status: String
    /// Vencimiento en milisegundos (0 si no tiene), tal como lo firmó el servidor.
    var until: Double
    /// Hora del servidor en milisegundos al responder.
    var now: Double
    var nonce: String
    var sig: String

    /// Texto exacto que firma el servidor (`signedText` en `functions/src/index.ts`).
    var signedText: String {
        "slots-license-v1|\(uid)|\(deviceId)|\(status)|\(Self.integer(until))|\(Self.integer(now))|\(nonce)"
    }

    private static func integer(_ value: Double) -> String { String(Int64(value)) }
}

enum LicenseVerdict: Equatable {
    case allowed
    case denied(Reason)

    enum Reason: Equatable {
        case badSignature, wrongAccount, wrongDevice
        /// El reloj de la Mac está antes de la última hora que firmó el servidor: alguien lo atrasó.
        case clockBehind
        /// Pasó la tolerancia sin conexión (14 días) o la prueba / el acceso gratis venció.
        case offlineExpired, ended
        case noAccessStatus
    }
}

struct LicenseVerifier {
    let publicKey: Curve25519.Signing.PublicKey

    /// Clave pública de producción. La privada vive solo en el secreto `LICENSE_SIGNING_KEY` del servidor.
    static let production: LicenseVerifier = {
        let der = Data(base64Encoded: "MCowBQYDK2VwAyEA2RW2zjzS9CT6ZgTo0zmHvB5uocJWr/oe5qkIoL67Xhg=")!
        // SPKI de Ed25519: 12 bytes de cabecera + 32 de clave.
        return LicenseVerifier(publicKey: try! Curve25519.Signing.PublicKey(rawRepresentation: der.suffix(32)))
    }()

    /// Margen para relojes que se desvían un poco (NTP, cambios de zona no afectan: todo va en UTC).
    static let clockSkew: TimeInterval = 5 * 60
    static let offlineTolerance: TimeInterval = 14 * 86_400

    func isSignatureValid(_ proof: LicenseProof) -> Bool {
        guard let sig = Data(base64Encoded: proof.sig) else { return false }
        return publicKey.isValidSignature(sig, for: Data(proof.signedText.utf8))
    }

    /// Decide si este comprobante da acceso ahora, con la hora local `now`. Es una función pura para poder probar cada caso.
    func verdict(for proof: LicenseProof, uid: String, deviceId: String, now: Date = Date()) -> LicenseVerdict {
        guard isSignatureValid(proof) else { return .denied(.badSignature) }
        guard proof.uid == uid else { return .denied(.wrongAccount) }
        guard proof.deviceId == deviceId else { return .denied(.wrongDevice) }
        let localMs = now.timeIntervalSince1970 * 1000
        if localMs < proof.now - Self.clockSkew * 1000 { return .denied(.clockBehind) }
        if localMs - proof.now > Self.offlineTolerance * 1000 { return .denied(.offlineExpired) }
        switch proof.status {
        case "trial", "free":
            // La prueba y el acceso gratis con fecha terminan en esa fecha aunque no haya conexión.
            if proof.until > 0, localMs >= proof.until { return .denied(.ended) }
            return .allowed
        case "active", "grace":
            return .allowed
        default:
            return .denied(.noAccessStatus)
        }
    }
}
