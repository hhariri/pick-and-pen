import SwiftUI
import SketchpadCore

/// Screens you can open on top of the guided flow.
enum Route: Hashable {
    case settings
    case why
    case circle
}

/// The navigation stack: the guided flow at the bottom, and Settings, "Why?" and the circle of fifths
/// pushed on top. Pushed screens get the standard iOS back button and swipe-to-go-back.
struct ContentView: View {
    @EnvironmentObject private var model: AppModel
    @State private var path: [Route] = []

    var body: some View {
        NavigationStack(path: $path) {
            FlowView(open: { path.append($0) })
                .navigationDestination(for: Route.self) { route in
                    switch route {
                    case .settings:
                        SettingsView()
                    case .why:
                        if model.song.key == nil {
                            // Nothing to explain yet: show the plain circle instead.
                            CircleView(startKey: Music.shared.defaultKey())
                        } else {
                            WhyView(onExploreKeys: { path.append(.circle) })
                        }
                    case .circle:
                        CircleView(startKey: model.song.key ?? Music.shared.defaultKey())
                    }
                }
        }
    }
}

struct ContentView_Previews: PreviewProvider {
    static var previews: some View {
        ContentView().environmentObject(AppModel.preview).preferredColorScheme(.dark)
    }
}
