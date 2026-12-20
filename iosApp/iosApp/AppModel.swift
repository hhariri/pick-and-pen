import SwiftUI
import Combine
import PickAndPenCore

/// The bridge between the shared Kotlin code and SwiftUI.
///
/// Kotlin owns the state: the song, which step you're on, the settings, what's playing.
/// This class watches that state and republishes it as @Published properties, which is
/// what SwiftUI understands. When a value changes, every view that reads it redraws.
///
/// Going the other way is simpler: views call Kotlin directly, for example
/// `model.flow.chooseFeel(feel: .sad)`. Kotlin updates its state, the watch below fires,
/// and the screen follows. The same one-way loop (event in, state out) as the Compose app.
final class AppModel: ObservableObject {
    private let app = PickAndPenApp()

    /// The flow's view model: call its functions to change the song.
    var flow: FlowViewModel { app.flow }
    var settingsModel: SettingsViewModel { app.settings }
    /// Plays chords, notes and loops.
    var sound: ChordSound { app.sound }

    @Published private(set) var state: FlowState
    @Published private(set) var settings: PickAndPenCore.Settings
    /// What's looping, or nil when nothing is.
    @Published private(set) var loop: LoopInfo?
    /// The bar that's sounding right now (counting from 0), while something loops.
    @Published private(set) var playingBar: Int?
    /// The beat of the bar that's sounding (0 to 3), while something loops.
    @Published private(set) var playingBeat: Int?
    /// True in the last beat of each bar, when Aim for the next shows the next chord's notes.
    @Published private(set) var inLastBeat = false
    /// Your songs, and which one is open.
    @Published private(set) var library: SongLibrary
    /// The song you just deleted, while Undo can still bring it back.
    @Published private(set) var lastDeleted: SavedSong?
    /// Which lessons you've finished and the page you were on in each. Home uses it for "Continue".
    @Published private(set) var progress = PickAndPenCore.Progress(done: [], pages: [:])

    private var watches: [Watching] = []
    private var ticker: AnyCancellable?

    init() {
        state = app.currentFlow()
        settings = app.currentSettings()
        library = app.currentLibrary()
        watches.append(app.watchFlow { [weak self] in self?.state = $0 })
        watches.append(app.watchSettings { [weak self] in self?.settings = $0 })
        watches.append(app.watchProgress { [weak self] in self?.progress = $0 })
        watches.append(app.watchLibrary { [weak self] in self?.library = $0 })
        watches.append(app.watchLastDeleted { [weak self] in self?.lastDeleted = $0 })
        watches.append(app.watchLoop { [weak self] in
            self?.loop = $0
            self?.updatePlayingBar()
        })
        // A loop is rendered once and repeated by the audio engine, so nothing tells us when the
        // bar changes. Instead we check the clock 20 times a second while something is playing.
        ticker = Timer.publish(every: 0.05, on: .main, in: .common).autoconnect()
            .sink { [weak self] _ in self?.updatePlayingBar() }
    }

    deinit {
        watches.forEach { $0.stop() }
    }

    var song: SongDraft { state.song }

    /// The open song's name, e.g. "Untitled in A minor".
    var songName: String { library.current.map { ComposeHelp.shared.displayName(song: $0) } ?? "New song" }

    /// Remembers the page you're on in a lesson.
    func reachPage(_ lessonId: String, _ page: Int) { app.reachPage(lessonId: lessonId, page: Int32(page)) }

    /// Remembers that you finished a lesson.
    func markDone(_ lessonId: String) { app.markDone(lessonId: lessonId) }

    /// One model for every Xcode preview. Kotlin's DataStore allows only one open copy of the
    /// settings file, so previews must share this rather than each making their own.
    static let preview = AppModel()

    private func updatePlayingBar() {
        let bar = loop.map { Int($0.currentBar()) }
        if bar != playingBar { playingBar = bar }
        let beat = loop.map { Int($0.currentBeat(beats: 4)) }
        if beat != playingBeat { playingBeat = beat }
        let last = loop?.inLastBeat(beats: 4) ?? false
        if last != inLastBeat { inLastBeat = last }
    }
}
