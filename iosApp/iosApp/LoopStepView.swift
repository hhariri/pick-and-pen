import SwiftUI
import PickAndPenCore

/// Your loop: one part going round, and three things to try over it, in order. Nothing is locked
/// and nothing is scored; a soft button suggests the next idea once you're comfortable.
/// The same screen as LoopStep.kt in the Compose app.
struct LoopStepView: View {
    @EnvironmentObject private var model: AppModel
    let openSettings: () -> Void

    @State private var started = false

    var body: some View {
        let song = model.song
        let chords = ComposeHelp.shared.loopChords(song: song)
        if let key = song.key, !chords.isEmpty {
            let settings = model.settings
            let isPlaying = started && model.loop != nil
            let bar = isPlaying ? min(model.playingBar ?? 0, chords.count - 1) : 0
            let beat = isPlaying ? model.playingBeat : nil
            let idea = song.practice
            let aimingAt = ComposeHelp.shared.aimingAt(chords: chords, bar: Int32(bar), inLastBeat: beat == 3,
                                                       window: settings.aimWindow, playing: isPlaying)
            // Fill the gap leaves room in the backing; the other ideas play every beat.
            let gap: FillMode? = idea == PracticeIdea.fill ? settings.fillMode : nil

            VStack(alignment: .leading, spacing: 14) {
                GlassPanel {
                    ChordStrip(chords: chords, current: isPlaying ? bar : nil)
                    if idea != PracticeIdea.land {
                        PracticeBeats(idea: idea, chords: chords, bar: bar, beat: beat,
                                      aimWindow: settings.aimWindow, fillMode: settings.fillMode)
                            .padding(.top, 8)
                    }
                    HStack(spacing: 12) {
                        PlayStopButton(isPlaying: isPlaying, size: 52) {
                            if isPlaying { stop() } else { play(chords, song: song, gap: gap) }
                        }
                        Text(isPlaying
                             ? "Looping at \(song.tempo) BPM, \(song.rhythm.name.lowercased()). Bar \(bar + 1) of \(chords.count)."
                             : "Press play to loop your chords at \(song.tempo) BPM.")
                            .font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.85))
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(.top, 12)
                }

                SectionLabel("Try this")
                PracticeTabs(selected: idea) { model.flow.choosePractice(idea: $0) }
                PracticeNeck(idea: idea, key: key, chords: chords, bar: bar, aimingAt: aimingAt,
                             isPlaying: isPlaying, openSettings: openSettings)

                if let next = ComposeHelp.shared.nextIdea(idea: idea) {
                    Button { model.flow.choosePractice(idea: next) } label: {
                        Text("Comfortable? Try \(next.doing)")
                            .font(AppFont.label).foregroundStyle(Stage.text)
                            .frame(maxWidth: .infinity, minHeight: 52)
                            .overlay(Capsule().strokeBorder(Stage.glassBorder))
                    }
                    .buttonStyle(.plain)
                }
            }
            // Switching idea or fill mode while it plays: start again with the new backing.
            .onChange(of: gap) { newGap in if started { play(chords, song: song, gap: newGap) } }
            .keepScreenOn(isPlaying)
            .onDisappear { stop() }
        }
    }

    private func play(_ chords: [Chord], song: SongDraft, gap: FillMode?) {
        started = true
        model.sound.loopWithGap(chords: chords, tempo: song.tempo, pattern: song.rhythm, gap: gap)
    }

    private func stop() {
        started = false
        model.sound.stop()
    }
}

struct LoopStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { LoopStepView(openSettings: {}).padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
