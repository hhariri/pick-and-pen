import SwiftUI
import PickAndPenCore

/// Screens you can open on top of Home.
enum Route: Hashable {
    case settings
    case why
    case circle
    /// A lesson, by its id ("intervals", "chords" or "keys").
    case lesson(String)
    /// A lesson opened at one page, e.g. Keys' numbers page from Compose.
    case lessonPage(String, Int)
    /// Your songs: where Compose opens.
    case songs
    /// The flow for the song that's open.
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
                        // Opens where you left it, and remembers where you get to.
                        let lesson = learning.lesson(id: id)
                        LessonView(
                            lesson: lesson,
                            sound: model.sound,
                            startPage: Int(model.progress.resumePage(lesson: lesson)),
                            onClose: { path.removeLast() },
                            onFinished: {
                                model.markDone(id)
                                path.removeLast()
                            },
                            // Compose replaces the lesson, so closing Compose comes back to Home.
                            onOpenCompose: { path = [.songs] },
                            onPage: { model.reachPage(id, $0) }
                        )
                    case .lessonPage(let id, let page):
                        // Opened from inside Compose: closing or finishing goes back there.
                        LessonView(
                            lesson: learning.lesson(id: id),
                            sound: model.sound,
                            startPage: page,
                            onClose: { path.removeLast() },
                            onFinished: { path.removeLast() },
                            onOpenCompose: { path.removeLast() }
                        )
                    case .songs:
                        SongsView(onBack: { path.removeLast() }, openFlow: { path.append(.compose) })
                    case .compose:
                        // Back goes to wherever the flow was opened from: Your songs, or Home's "Carry on".
                        FlowView(open: { path.append($0) }, onHome: { model.sound.stop(); path.removeLast() })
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
