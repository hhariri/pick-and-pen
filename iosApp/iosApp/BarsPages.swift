import SwiftUI
import SketchpadCore

// The Bars and beats lesson, matching BarsLesson.kt in the Compose app: the pulse, bars, a chord per
// bar, how long a song is, and counting in three. Everything is heard against a click you start and stop.

let barsTitles = [
    "A beat is the pulse",
    "Beats come in groups",
    "One chord per bar",
    "How long is a song?",
    "Not everything is in 4",
]

private let bars = BarsAndBeats.shared

struct BarsPage: View {
    let page: Int
    let player: LessonPlayer

    var body: some View {
        switch page {
        case 0: Pulse(player: player)
        case 1: Groups(player: player)
        case 2: ChordPerBar(player: player)
        case 3: HowLong()
        default: Threes(player: player)
        }
    }
}

/// Calls [onBeat] with how many beats have gone by, until the task is cancelled (the click is
/// stopped or the page left). Timed from the start, so the click doesn't drift.
@MainActor
private func ticks(bpm: Int, onBeat: (Int) -> Void) async {
    let start = Date()
    var n = 0
    while !Task.isCancelled {
        onBeat(n)
        n += 1
        let wait = Double(n) * 60.0 / Double(bpm) - Date().timeIntervalSince(start)
        if wait > 0 { try? await Task.sleep(nanoseconds: UInt64(wait * 1_000_000_000)) }
    }
}

private struct StartStop: View {
    let running: Bool
    let toggle: () -> Void
    var body: some View {
        PlayButton(running ? bars.STOP : bars.START, highlighted: !running, action: toggle)
    }
}

/// One box per beat, the current one lit; the 1 is gold so the start of the bar stands out.
private struct BeatBoxes: View {
    let beats: Int
    let current: Int?
    var body: some View {
        HStack(spacing: 6) {
            ForEach(0..<beats, id: \.self) { i in
                let lit = current == i
                Text("\(i + 1)").font(AppFont.headline)
                    .foregroundStyle(lit ? Stage.onAccent : Stage.subtleText)
                    .frame(maxWidth: .infinity, minHeight: 56)
                    .background(lit ? (i == 0 ? Stage.root : Stage.accent) : Stage.faint,
                                in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            }
        }
    }
}

private struct Pulse: View {
    let player: LessonPlayer
    @State private var bpm = 60
    @State private var running = false
    @State private var lastBeat: Date?
    @State private var flash = false
    @State private var hit: Bool?
    @State private var lastOffset: Int64?

    var body: some View {
        BodyText(bars.PULSE)
        Chips(options: bars.tempos.map { Int(truncating: $0) }, selected: bpm, label: { "\($0) BPM" }) { bpm = $0 }
        SmallText(bars.tempoText(bpm: Int32(bpm)))
        LessonPanel {
            BeatBoxes(beats: 1, current: flash ? 0 : nil)
            StartStop(running: running) { running.toggle() }
            Button {
                guard let last = lastBeat else { return }
                let since = Int64(Date().timeIntervalSince(last) * 1000)
                hit = bars.onTheBeat(sinceBeat: since, bpm: Int32(bpm))
                lastOffset = bars.offset(sinceBeat: since, bpm: Int32(bpm))
                Task { try? await Task.sleep(nanoseconds: 250_000_000); hit = nil }
            } label: {
                Text(bars.TAP_ALONG).font(AppFont.titleMedium)
                    .foregroundStyle(hit == true ? Stage.onRoot : Stage.text)
                    .frame(maxWidth: .infinity, minHeight: 64)
                    .background(hit == true ? Stage.root : hit == false ? Stage.flatSeventh : Stage.glass,
                                in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(Stage.glassBorder))
            }
            .buttonStyle(.plain)
            if let offset = lastOffset { TimingMeter(offset: offset, bpm: bpm) }
            SmallText(bars.TAP_HINT)
        }
        .task(id: "\(running)-\(bpm)") {
            guard running else { return }
            await ticks(bpm: bpm) { _ in
                lastBeat = Date()
                player.note(Int(bars.CLICK))
                flash = true
                Task { try? await Task.sleep(nanoseconds: 150_000_000); flash = false }
            }
        }
    }
}

/// Where the last tap landed: a line from early to late with the beat in the middle.
private struct TimingMeter: View {
    let offset: Int64
    let bpm: Int

    var body: some View {
        let on = abs(offset) <= bars.ON_BEAT_MILLIS
        let colour = on ? Stage.root : Stage.flatSeventh
        VStack(alignment: .leading, spacing: 4) {
            GeometryReader { geo in
                let dot: CGFloat = 18
                let x = (geo.size.width - dot) * CGFloat(bars.meter(offset: offset, bpm: Int32(bpm)))
                ZStack(alignment: .leading) {
                    Rectangle().fill(Stage.faint).frame(height: 2)
                    Rectangle().fill(Stage.text).frame(width: 2, height: 24).position(x: geo.size.width / 2, y: 12)
                    Circle().fill(colour).frame(width: dot, height: dot).offset(x: x)
                }
                .frame(height: 24)
            }
            .frame(height: 24)
            HStack {
                Text(bars.EARLY)
                Spacer()
                Text(bars.LATE)
            }
            .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
            Text(bars.tapText(offset: offset)).font(AppFont.bodyMedium)
                .foregroundStyle(on ? Stage.root : Stage.text)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

private struct Groups: View {
    let player: LessonPlayer
    @State private var running = false
    @State private var tick: Int?

    var body: some View {
        BodyText(bars.GROUPS)
        LessonPanel {
            BeatBoxes(beats: 4, current: tick.map { $0 % 4 })
            StartStop(running: running) { running.toggle() }
        }
        .task(id: running) {
            tick = nil
            guard running else { return }
            await ticks(bpm: 90) { n in
                tick = n
                player.note(Int(n % 4 == 0 ? bars.CLICK_ONE : bars.CLICK))
            }
        }
        SmallText(bars.FOUR_FOUR)
    }
}

/// The C Am F G loop against a counter, with the chord name above. Shared by pages 3 and 5.
private struct ChordLoop: View {
    let player: LessonPlayer
    let beats: Int
    let perBar: Int
    @State private var running = false
    @State private var tick: Int?
    private let chords = BarsAndBeats.shared.loopNotes().map { $0.map { Int(truncating: $0) } }

    private func chord(_ n: Int) -> Int {
        Int(bars.chordAt(bar: Int32(n / beats), beat: Int32(n % beats), beats: Int32(beats), perBar: Int32(perBar)))
    }

    var body: some View {
        LessonPanel {
            Text(tick.map { bars.loop[chord($0)] } ?? bars.loop.joined(separator: "  "))
                .font(AppFont.display).foregroundStyle(Stage.text)
            if let t = tick {
                let loopBars = bars.loop.count / perBar
                SmallText("Bar \(t / beats % loopBars + 1) of \(loopBars)")
            }
            BeatBoxes(beats: beats, current: tick.map { $0 % beats })
            StartStop(running: running) { running.toggle() }
        }
        .task(id: "\(running)-\(beats)-\(perBar)") {
            tick = nil
            guard running else { return }
            await ticks(bpm: Int(bars.LOOP_TEMPO)) { n in
                tick = n
                let beat = n % beats
                if beat % (beats / perBar) == 0 { player.together(chords[chord(n)]) }
                player.note(Int(beat == 0 ? bars.CLICK_ONE : bars.CLICK))
            }
        }
        .onChange(of: "\(beats)-\(perBar)") { _ in running = false }
    }
}

private struct ChordPerBar: View {
    let player: LessonPlayer
    @State private var perBar = 1

    var body: some View {
        BodyText(bars.CHORD_PER_BAR)
        Chips(options: [1, 2], selected: perBar, label: { $0 == 1 ? "One chord per bar" : bars.TWO_PER_BAR }) { perBar = $0 }
        ChordLoop(player: player, beats: 4, perBar: perBar)
        if perBar == 2 { SmallText(bars.TWO_PER_BAR_TEXT) }
    }
}

private struct HowLong: View {
    @State private var barCount = 8
    @State private var speed = 1

    var body: some View {
        let speeds = bars.speeds
        let bpm = Int(truncating: speeds[speed].second!)
        BodyText(bars.HOW_LONG)
        Chips(options: bars.barCounts.map { Int(truncating: $0) }, selected: barCount, label: { "\($0) bars" }) { barCount = $0 }
        Chips(options: Array(0..<speeds.count), selected: speed,
              label: { "\(speeds[$0].first!) (\(Int(truncating: speeds[$0].second!)) BPM)" }) { speed = $0 }
        LessonPanel {
            // One block per bar, in rows of four, so 8 and 16 look like what they are: 4s stacked up.
            ForEach(0..<(barCount / 4), id: \.self) { _ in
                HStack(spacing: 6) {
                    ForEach(0..<4, id: \.self) { _ in
                        RoundedRectangle(cornerRadius: 6, style: .continuous).fill(Stage.accent.opacity(0.35)).frame(height: 20)
                    }
                }
            }
            BodyText(bars.lengthText(bars: Int32(barCount), bpm: Int32(bpm), beats: 4))
        }
    }
}

private struct Threes: View {
    let player: LessonPlayer
    @State private var beats = 3

    var body: some View {
        BodyText(bars.THREES)
        Chips(options: bars.meters.map { Int(truncating: $0) }, selected: beats, label: { bars.meterName(beats: Int32($0)) }) { beats = $0 }
        ChordLoop(player: player, beats: beats, perBar: 1)
    }
}
