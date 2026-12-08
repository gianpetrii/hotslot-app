import CryptoKit
import StoreKit
import UIKit

/// Suscripción anual de Slots dentro de la app (StoreKit 2). Apple exige este cobro para desbloquear la app en iPhone.
/// El servidor unifica esta fuente con la de Polar: una suscripción vale en todas las plataformas.
@MainActor @Observable
final class SubscriptionService {
    /// Producto de renovación automática, grupo «Slots». Tiene que existir igual en App Store Connect.
    static let productID = "com.hotslot.app.annual"

    private(set) var product: Product?
    private(set) var isPurchasing = false
    private(set) var isRestoring = false
    /// Suscripción vigente en este Apple ID (verificada por StoreKit en el dispositivo).
    private(set) var hasEntitlement = false
    private(set) var expiresAt: Date?
    /// Transacción firmada por Apple: se la mandamos al servidor para que valga también en el Mac.
    private(set) var signedTransaction: String?
    var errorMessage: String?
    /// Avisa cuando cambia el estado de la suscripción.
    var onChange: (() -> Void)?

    private var updatesTask: Task<Void, Never>?

    /// «USD 9,99» (o el precio local de la persona).
    var priceText: String { product?.displayPrice ?? "USD 9,99" }

    func start() {
        guard updatesTask == nil else { return }
        updatesTask = Task { [weak self] in
            for await result in Transaction.updates {
                await self?.handle(result)
            }
        }
        Task {
            await loadProduct()
            await refreshEntitlement()
        }
    }

    func loadProduct() async {
        guard product == nil else { return }
        product = try? await Product.products(for: [Self.productID]).first
    }

    /// El token liga la compra con la cuenta de Slots (el servidor lo ve en las notificaciones de Apple).
    static func accountToken(for uid: String) -> UUID {
        let bytes = Array(SHA256.hash(data: Data("slots.\(uid)".utf8)).prefix(16))
        return UUID(uuid: (bytes[0], bytes[1], bytes[2], bytes[3], bytes[4], bytes[5], bytes[6], bytes[7],
                           bytes[8], bytes[9], bytes[10], bytes[11], bytes[12], bytes[13], bytes[14], bytes[15]))
    }

    func purchase(uid: String) async {
        guard !isPurchasing else { return }
        errorMessage = nil
        await loadProduct()
        guard let product else {
            errorMessage = tr("No pudimos cargar la suscripción. Revisá tu conexión y probá de nuevo.")
            return
        }
        isPurchasing = true
        defer { isPurchasing = false }
        do {
            let result = try await product.purchase(options: [.appAccountToken(Self.accountToken(for: uid))])
            switch result {
            case .success(let verification):
                await handle(verification)
            case .pending:
                errorMessage = tr("La compra quedó pendiente de aprobación. Cuando se apruebe, Slots se desbloquea solo.")
            case .userCancelled:
                break
            @unknown default:
                break
            }
        } catch {
            errorMessage = tr("No se pudo completar la compra. Probá de nuevo.")
        }
    }

    /// «Restaurar compras»: Apple lo exige. Sincroniza con el Apple ID y vuelve a leer la suscripción.
    func restore() async {
        guard !isRestoring else { return }
        errorMessage = nil
        isRestoring = true
        defer { isRestoring = false }
        do { try await AppStore.sync() } catch { errorMessage = tr("No se pudo restaurar. Probá de nuevo.") }
        await refreshEntitlement()
        if !hasEntitlement && errorMessage == nil { errorMessage = tr("No encontramos una suscripción en este Apple ID.") }
    }

    func refreshEntitlement() async {
        var active: (Transaction, String)?
        for await result in Transaction.currentEntitlements {
            guard case .verified(let transaction) = result,
                  transaction.productID == Self.productID,
                  transaction.revocationDate == nil,
                  (transaction.expirationDate ?? .distantFuture) > Date() else { continue }
            if active == nil || (transaction.expirationDate ?? .distantFuture) > (active!.0.expirationDate ?? .distantFuture) {
                active = (transaction, result.jwsRepresentation)
            }
        }
        let changed = hasEntitlement != (active != nil) || signedTransaction != active?.1
        hasEntitlement = active != nil
        expiresAt = active?.0.expirationDate
        signedTransaction = active?.1
        if changed { onChange?() }
    }

    private func handle(_ verification: VerificationResult<Transaction>) async {
        guard case .verified(let transaction) = verification else {
            errorMessage = tr("No pudimos verificar la compra con Apple. Probá de nuevo.")
            return
        }
        await transaction.finish()
        await refreshEntitlement()
    }

    /// Pantalla de Apple para cambiar o cancelar la suscripción.
    func manage() {
        guard let scene = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene }).first else { return }
        Task { try? await AppStore.showManageSubscriptions(in: scene) }
    }
}
