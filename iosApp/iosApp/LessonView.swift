import SwiftUI
import PickAndPenCore

/// A lesson: a few pages you move through at your own pace. Close and progress on top, the page in the
/// middle, Back and Next at the bottom. Next is always available: nothing has to be "passed".
/// The same layout as LessonScreen.kt in the Compose app.
struct LessonView: View {
    @EnvironmentObject private var model: AppModel
    let lesson: LearnLesson
    let onClose: () -> Void
    let onFinished: () -> Void
    let onOpenCompose: () -> Void
    /// Told the page you're on, so Home can bring you back to it. Nil when this visit shouldn't count.
    var onPage: ((Int) -> Void)? = nil

    @State private var page: Int
    /// Made once per lesson, so a sound still playing can be cut off when you move on.
    @State private var player: LessonPlayer

    init(lesson: LearnLesson, sound: ChordSound, startPage: Int = 0,
         onClose: @escaping () -> Void, onFinished: @escaping () -> Void, onOpenCompose: @escaping () -> Void,
         onPage: ((Int) -> Void)? = nil) {
        self.lesson = lesson
        self.onPage = onPage
        self.onClose = onClose
        self.onFinished = onFinished
        self.onOpenCompose = onOpenCompose
        _page = State(initialValue: startPage)
        _player = State(initialValue: LessonPlayer(sound: sound))
    }

    private var titles: [String] {
        switch lesson.id {
        case "intervals": return intervalsTitles
        case "keys": return keysTitles
        case "bars": return barsTitles
        default: return chordsTitles
        }
    }
    private var pages: Int { Int(lesson.pages) }

    var body: some View {
        let leftHanded = model.settings.handedness == Handedness.left
        VStack(spacing: 0) {
            header()
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    SectionLabel("\(lesson.title) · \(page + 1) of \(pages)")
                    Text(titles[page])
                        .font(AppFont.headline).foregroundStyle(Stage.text)
                        .fixedSize(horizontal: false, vertical: true)
                    switch lesson.id {
                    case "intervals": IntervalsPage(page: page, player: player, leftHanded: leftHanded)
                    case "keys": KeysPage(page: page, player: player, leftHanded: leftHanded)
                    case "bars": BarsPage(page: page, player: player)
                    default: ChordsPage(page: page, player: player, leftHanded: leftHanded, onOpenCompose: onOpenCompose)
                    }
                }
                .padding(.top, 18)
                .padding(.bottom, 16)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            // A fresh scroll position and fresh page state for every page.
            .id(page)
            footer()
        }
        .padding(.horizontal, 20)
        .onAppear { onPage?(page) }
        .onChange(of: page) { now in onPage?(now) }
        .stageBackground()
        .toolbar(.hidden, for: .navigationBar)
        .onDisappear { player.stop() }
    }

    private func header() -> some View {
        HStack(spacing: 0) {
            CircleButton(symbol: "xmark", size: 36, action: onClose)
                .accessibilityLabel("Close")
            HStack(spacing: 5) {
                ForEach(0..<pages, id: \.self) { i in
                    Capsule().fill(i <= page ? Stage.root : Stage.faint).frame(height: 4)
                }
            }
            .padding(.horizontal, 14)
            // Back to page 1. Only once you've moved on, and the lesson's Done mark stays.
            if page > 0 {
                CircleButton(symbol: "arrow.counterclockwise", size: 36) { player.stop(); page = 0 }
                    .accessibilityLabel("Start over")
                    .padding(.trailing, 12)
            }
            Text(model.settings.handedness.label).font(AppFont.labelMedium).foregroundStyle(Stage.subtleText)
        }
        .padding(.top, 14)
    }

    private func footer() -> some View {
        let last = page == pages - 1
        return HStack(spacing: 8) {
            if page > 0 {
                Button("Back") { page -= 1 }
                    .font(AppFont.label)
                    .foregroundStyle(Stage.subtleText)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 14)
            }
            PrimaryButton(title: last ? "Done" : "Next  →") {
                Haptics.pick()
                player.stop()
                if last { onFinished() } else { page += 1 }
            }
        }
        .padding(.bottom, 8)
    }
}

struct LessonView_Previews: PreviewProvider {
    static func preview(_ id: String, _ page: Int) -> some View {
        LessonView(lesson: learning.lesson(id: id), sound: AppModel.preview.sound, startPage: page,
                   onClose: {}, onFinished: {}, onOpenCompose: {})
            .previewDisplayName("\(id.capitalized) \(page + 1)")
    }

    static var previews: some View {
        Group {
            ForEach(0..<8) { preview("intervals", $0) }
            ForEach(0..<6) { preview("chords", $0) }
        }
        .environmentObject(AppModel.preview)
        .preferredColorScheme(.dark)
    }
}
