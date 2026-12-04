import GoogleSignIn
import SwiftUI

@main
struct SlotsApp: App {
    @State private var model = AppModel()
    @State private var account = AccountService()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .environment(account)
                .preferredColorScheme(.light)
                .onAppear { account.start() }
                // Vuelta del inicio de sesión con Google.
                .onOpenURL { GIDSignIn.sharedInstance.handle($0) }
        }
    }
}
