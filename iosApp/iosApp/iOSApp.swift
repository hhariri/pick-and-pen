import SwiftUI

/// The app's entry point. It makes the one AppModel (which starts the shared Kotlin code)
/// and hands it to every screen through the environment.
@main
struct iOSApp: App {
    @StateObject private var model = AppModel()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(model)
                // The Stage look is dark, so system pieces (navigation bar, menus, steppers) match it.
                .preferredColorScheme(.dark)
                .tint(.white)
        }
    }
}
