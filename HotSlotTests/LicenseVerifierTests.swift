import CryptoKit
import XCTest
@testable import HotSlot

/// Casos de la licencia en el cliente: firma, caché adulterado, reloj atrasado, offline y vencimientos.
final class LicenseVerifierTests: XCTestCase {
    private let key = Curve25519.Signing.PrivateKey()
    private var verifier: LicenseVerifier { LicenseVerifier(publicKey: key.publicKey) }
    private let uid = "cuentaA", device = "mac-1"
    private let t0 = Date(timeIntervalSince1970: 1_800_000_000)

    private func proof(status: String = "trial", until: Double = 0, now: Date? = nil, uid: String? = nil, device: String? = nil, nonce: String = "n1") -> LicenseProof {
        var p = LicenseProof(uid: uid ?? self.uid, deviceId: device ?? self.device, status: status, until: until, now: (now ?? t0).timeIntervalSince1970 * 1000, nonce: nonce, sig: "")
        p.sig = (try! key.signature(for: Data(p.signedText.utf8))).base64EncodedString()
        return p
    }
    private func verdict(_ p: LicenseProof, at date: Date? = nil, uid: String? = nil, device: String? = nil) -> LicenseVerdict {
        verifier.verdict(for: p, uid: uid ?? self.uid, deviceId: device ?? self.device, now: date ?? t0)
    }
    private func ms(_ date: Date) -> Double { date.timeIntervalSince1970 * 1000 }

    func testValidTrialAllowsAccess() {
        XCTAssertEqual(verdict(proof(until: ms(t0 + 20 * 86_400))), .allowed)
    }

    func testEditedStatusOrExpiryBreaksSignature() {
        var p = proof(status: "expired")
        p.status = "active" // alguien edita license-cache.json
        XCTAssertEqual(verdict(p), .denied(.badSignature))
        var q = proof(until: ms(t0 + 86_400))
        q.until = ms(t0 + 3650 * 86_400)
        XCTAssertEqual(verdict(q), .denied(.badSignature))
        var r = proof()
        r.now += 365 * 86_400_000 // adelantar la hora firmada para que nunca venza
        XCTAssertEqual(verdict(r), .denied(.badSignature))
    }

    func testGarbageOrForeignSignatureIsRejected() {
        var p = proof()
        p.sig = "AAAA"
        XCTAssertEqual(verdict(p), .denied(.badSignature))
        p.sig = "no es base64!!"
        XCTAssertEqual(verdict(p), .denied(.badSignature))
        // Firmado con otra clave (servidor falso).
        let otro = Curve25519.Signing.PrivateKey()
        var f = proof()
        f.sig = (try! otro.signature(for: Data(f.signedText.utf8))).base64EncodedString()
        XCTAssertEqual(verdict(f), .denied(.badSignature))
    }

    func testProofFromAnotherAccountOrDeviceIsRejected() {
        XCTAssertEqual(verdict(proof(), uid: "cuentaB"), .denied(.wrongAccount))
        XCTAssertEqual(verdict(proof(), device: "otra-mac"), .denied(.wrongDevice))
    }

    func testClockSetBackwardsIsDetected() {
        let p = proof(now: t0)
        XCTAssertEqual(verdict(p, at: t0 - 3600), .denied(.clockBehind))
        XCTAssertEqual(verdict(p, at: t0 - 120), .allowed, "una desviación chica del reloj se tolera")
    }

    func testOfflineToleranceIsFourteenDays() {
        let p = proof(status: "active", until: ms(t0 + 300 * 86_400))
        XCTAssertEqual(verdict(p, at: t0 + 13 * 86_400), .allowed)
        XCTAssertEqual(verdict(p, at: t0 + 14 * 86_400 + 60), .denied(.offlineExpired))
    }

    func testTrialEndsOnItsDateEvenOffline() {
        let p = proof(until: ms(t0 + 5 * 86_400))
        XCTAssertEqual(verdict(p, at: t0 + 4 * 86_400), .allowed)
        XCTAssertEqual(verdict(p, at: t0 + 5 * 86_400 + 1), .denied(.ended))
    }

    func testFreeAccessWithExpiryAndWithout() {
        XCTAssertEqual(verdict(proof(status: "free"), at: t0 + 10 * 86_400), .allowed, "sin fecha no vence")
        let con = proof(status: "free", until: ms(t0 + 3 * 86_400))
        XCTAssertEqual(verdict(con, at: t0 + 2 * 86_400), .allowed)
        XCTAssertEqual(verdict(con, at: t0 + 4 * 86_400), .denied(.ended))
    }

    func testActiveAndGraceAllowButBlockedStatesDeny() {
        XCTAssertEqual(verdict(proof(status: "active", until: ms(t0 + 86_400))), .allowed)
        XCTAssertEqual(verdict(proof(status: "grace", until: ms(t0 + 86_400))), .allowed)
        for status in ["expired", "deviceLimit", "needsVerification", "cualquier-cosa"] {
            XCTAssertEqual(verdict(proof(status: status)), .denied(.noAccessStatus), status)
        }
    }

    func testReplayedOldResponseCannotExtendPastToleranceOrTrial() {
        // Una respuesta "trial" guardada hace 60 días y repetida hoy no sirve: ni por la fecha de la prueba ni por la tolerancia.
        let vieja = proof(until: ms(t0 + 30 * 86_400))
        XCTAssertEqual(verdict(vieja, at: t0 + 60 * 86_400), .denied(.offlineExpired))
    }

    /// Respuesta real del servidor (emulador, clave de prueba): comprueba que Node y Swift arman y verifican el mismo texto firmado.
    func testRealServerResponseVerifies() throws {
        let der = Data(base64Encoded: "MCowBQYDK2VwAyEAi0HfYIV187MKdVo7WqXuYDQ/AYvsIQG7K7ERhofnd1c=")!
        let real = LicenseVerifier(publicKey: try Curve25519.Signing.PublicKey(rawRepresentation: der.suffix(32)))
        let p = LicenseProof(uid: "fixtureuid0000000000001", deviceId: "fixture-device-1", status: "trial", until: 1_800_588_239_000, now: 1_797_996_239_626, nonce: "fixture-nonce",
                             sig: "IdxfBfyUm/6dwKxIUo8o78gKSQi2BfRmpRJu+lpzvoxCQBCmCnYQRaPY2xySRPLLE9cnHEyZGcJYdfcXkCiyDg==")
        XCTAssertTrue(real.isSignatureValid(p))
        var mala = p
        mala.status = "active"
        XCTAssertFalse(real.isSignatureValid(mala))
        XCTAssertEqual(real.verdict(for: p, uid: p.uid, deviceId: p.deviceId, now: Date(timeIntervalSince1970: 1_797_996_300)), .allowed)
    }

    func testProductionKeyParses() {
        _ = LicenseVerifier.production
    }
}
