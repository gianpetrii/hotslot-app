import GoogleSignIn
import SwiftUI

@main
struct SlotsApp: App {
    @State private var model = AppModel()
    @State private var account = AccountService()
    @State private var license = LicenseService()
    @State private var subscription = SubscriptionService()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .environment(account)
                .environment(license)
                .environment(subscription)
                .onAppear {
                    AppearanceMode.apply()
                    account.start()
                    license.start(account: account)
                    account.onChange = {
                        if account.isSignedIn { license.refreshIfNeeded(force: true) } else { license.signedOut() }
                    }
                    subscription.onChange = {
                        license.hasLocalSubscription = subscription.hasEntitlement
                        license.signedTransaction = subscription.signedTransaction
                        license.refreshIfNeeded(force: true)
                    }
                    subscription.start()
                    license.refreshIfNeeded()
                }
                .onChange(of: scenePhase) { _, phase in
                    if phase == .active { license.refreshIfNeeded(); AppearanceMode.apply() }
                }
                // Vuelta del inicio de sesión con Google.
                .onOpenURL { GIDSignIn.sharedInstance.handle($0) }
        }
    }
}
