import SwiftUI
import PickAndPenCore

/// Play the song: the whole song going round (or one part of it on a loop), with the same three
/// things to try as Your loop. The timeline shows where you are.
/// The same screen as PlaySongStep.kt in the Compose app.
struct PlaySongStepView: View {
    @EnvironmentObject private var model: AppModel
    let openSettings: () -> Void

    @State private var wholeSong = true
    @State private var looped = 0
    @State private var started = false

    var body: some View {
        let song = model.song
        let lengths = ComposeHelp.shared.lengths(song: song).map { Int(truncating: $0) }
        let section = min(looped, max(song.order.count - 1, 0))
        let chords = wholeSong ? Music.shared.songChords(song: song) : ComposeHelp.shared.blockChords(song: song, index: Int32(section))
        if let key = song.key, !chords.isEmpty, !lengths.isEmpty {
            let settings = model.settings
            let isPlaying = started && model.loop != nil
            let bar = isPlaying ? min(model.playingBar ?? 0, chords.count - 1) : 0
            let beat = isPlaying ? model.playingBeat : nil
            let now = wholeSong ? position(bar, lengths) : (section, bar)
            let partName = ComposeHelp.shared.part(song: song, entry: song.order[now.0])?.type.label ?? ""
            let idea = song.practice
            let aimingAt = ComposeHelp.shared.aimingAt(chords: chords, bar: Int32(bar), inLastBeat: beat == 3,
                                                       window: settings.aimWindow, playing: isPlaying)
            let gap: FillMode? = idea == PracticeIdea.fill ? settings.fillMode : nil

            VStack(alignment: .leading, spacing: 14) {
                GlassPanel {
                    SectionLabel(ComposeHelp.shared.timelineTitle(song: song)).padding(.bottom, 10)
                    SongTimeline(
                        song: song,
                        playing: isPlaying || !wholeSong ? now.0 : nil,
                        playhead: isPlaying ? (Double(now.1) + Double(beat ?? 0) / 4) / Double(max(lengths[now.0], 1)) : nil,
                        onTap: { i in
                            looped = i
                            wholeSong = false
                        }
                    )
                    HStack(spacing: 8) {
                        Chip(title: "Whole song", selected: wholeSong) { wholeSong = true }
                        Chip(title: "Loop this part", selected: !wholeSong) {
                            looped = now.0
                            wholeSong = false
                        }
                    }
                    .padding(.top, 12)
                    SectionLabel(wholeSong ? "Now: \(partName)" : "Looping: \(partName)").padding(.top, 12).padding(.bottom, 8)
                    ChordStrip(chords: ComposeHelp.shared.blockChords(song: song, index: Int32(now.0)), current: isPlaying ? now.1 : nil)
                    if idea != PracticeIdea.land {
                        PracticeBeats(idea: idea, chords: chords, bar: bar, beat: beat,
                                      aimWindow: settings.aimWindow, fillMode: settings.fillMode)
                            .padding(.top, 8)
                    }
                    HStack(spacing: 12) {
                        PlayStopButton(isPlaying: isPlaying, size: 52) {
                            if isPlaying { stop() } else { play(chords, song: song, gap: gap) }
                        }
                        Text(status(isPlaying: isPlaying, partName: partName, now: now, bar: bar, chords: chords.count, lengths: lengths, tempo: song.tempo))
                            .font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.85))
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(.top, 12)
                }

                SectionLabel("Try this")
                PracticeTabs(selected: idea) { model.flow.choosePractice(idea: $0) }
                PracticeNeck(idea: idea, key: key, chords: chords, bar: bar, aimingAt: aimingAt,
                             isPlaying: isPlaying, openSettings: openSettings)
            }
            // A new backing (another part, whole song, fill mode): start again with it.
            .onChange(of: gap) { newGap in if started { play(chords, song: song, gap: newGap) } }
            .onChange(of: wholeSong) { _ in restart(song: song, gap: gap) }
            .onChange(of: looped) { _ in restart(song: song, gap: gap) }
            .keepScreenOn(isPlaying)
            .onDisappear { stop() }
        }
    }

    /// Which block of the order a bar of the whole song falls in, and which bar inside it.
    private func position(_ bar: Int, _ lengths: [Int]) -> (Int, Int) {
        var start = 0
        for (i, bars) in lengths.enumerated() {
            if bar < start + bars { return (i, bar - start) }
            start += bars
        }
        return (0, 0)
    }

    private func status(isPlaying: Bool, partName: String, now: (Int, Int), bar: Int, chords: Int, lengths: [Int], tempo: Int32) -> String {
        switch (isPlaying, wholeSong) {
        case (false, true): return "Press play to hear the whole song at \(tempo) BPM. It goes round when it ends."
        case (false, false): return "Press play to loop the \(partName.lowercased()). Tap another part in the timeline to loop that one."
        case (true, true): return "\(partName), bar \(now.1 + 1) of \(lengths[now.0]). Bar \(bar + 1) of \(chords) in the song."
        case (true, false): return "Looping the \(partName.lowercased()), bar \(bar + 1) of \(chords)."
        }
    }

    private func restart(song: SongDraft, gap: FillMode?) {
        guard started else { return }
        let section = min(looped, max(song.order.count - 1, 0))
        let chords = wholeSong ? Music.shared.songChords(song: song) : ComposeHelp.shared.blockChords(song: song, index: Int32(section))
        if !chords.isEmpty { play(chords, song: song, gap: gap) }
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

struct PlaySongStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { PlaySongStepView(openSettings: {}).padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
