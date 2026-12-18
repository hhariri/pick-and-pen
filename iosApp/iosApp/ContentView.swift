import SwiftUI
import SketchpadCore

/// Screens you can open on top of Home.
enum Route: Hashable {
    case settings
    case why
    case circle
    /// A lesson, by its id ("intervals" or "chords").
    case lesson(String)
    /// The guided flow for writing a song.
    case compose
}

/// The navigation stack: Home at the bottom, with lessons, Compose, Settings, "Why?" and the circle of
/// fifths pushed on top. Settings, "Why?" and the circle get the standard iOS back button; lessons and
/// Compose have their own close button.
struct ContentView: View {
    @EnvironmentObject private var model: AppModel
    @State private var path: [Route] = []

    var body: some View {
        NavigationStack(path: $path) {
            HomeView(open: { path.append($0) })
                .navigationDestination(for: Route.self) { route in
                    switch route {
                    case .lesson(let id):
                        LessonView(
                            lesson: learning.lesson(id: id),
                            sound: model.sound,
                            onClose: { path.removeLast() },
                            onFinished: {
                                model.markDone(id)
                                path.removeLast()
                            },
                            // Compose replaces the lesson, so closing Compose comes back to Home.
                            onOpenCompose: { path = [.compose] }
                        )
                    case .compose:
                        FlowView(open: { path.append($0) }, onHome: { path.removeAll() })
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
