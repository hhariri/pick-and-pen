import SwiftUI
import PickAndPenCore

// Small pieces the lesson pages share, matching ui/learn/LessonParts.kt in the Compose app.

/// Shorthand for the shared Kotlin lesson helpers (core/src/iosMain/.../ios/Learning.kt).
let learning = Learning.shared

/// The MIDI note at a string (0 is low E) and fret.
func midiAt(_ string: Int, _ fret: Int) -> Int {
    Int(learning.midi(string: Int32(string), fret: Int32(fret)))
}

func noteName(_ midi: Int) -> String { learning.noteName(midi: Int32(midi)) }

/// The short label for a distance in frets, e.g. 4 is "3" and 12 is "8".
func distanceLabel(_ frets: Int) -> String { learning.label(frets: Int32(frets)) }

func stringName(_ string: Int) -> String { learning.stringName(string: Int32(string)) }

// Kotlin lists of numbers arrive in Swift as [KotlinInt]. These turn them into plain Ints and back.
extension Array where Element == KotlinInt {
    var ints: [Int] { map { Int($0.int32Value) } }
}

extension Array where Element == Int {
    var kotlin: [KotlinInt] { map { KotlinInt(int: Int32($0)) } }
}

/// A neck dot coloured by its label. [shown] is what's written in it, if different (e.g. a note name).
func labelledDot(_ string: Int, _ fret: Int, _ label: String, shown: String? = nil) -> NeckDot {
    let (bg, fg) = Stage.colours(forLabel: label)
    return NeckDot(string: string, fret: fret, label: shown ?? label, colour: bg, textColour: fg)
}

/// A plain note dot (no job yet), e.g. the note names on the first page.
func noteDot(_ string: Int, _ fret: Int, _ name: String) -> NeckDot {
    NeckDot(string: string, fret: fret, label: name, colour: Stage.hiddenNote, textColour: Stage.onAccent)
}

/// Plays things in the background so pages stay simple. A new request cancels the last one,
/// so tapping quickly never stacks up sounds.
final class LessonPlayer {
    private let sound: ChordSound
    private var task: Task<Void, Never>?

    init(sound: ChordSound) { self.sound = sound }

    /// The Playback speed from Settings: every gap below is scaled by it.
    private var pace: Double { Double(sound.pace.factor) }

    func note(_ midi: Int) {
        task?.cancel()
        sound.playNote(midi: Int32(midi))
    }

    /// A metronome tick. Doesn't cancel anything, so it can sit under a chord.
    func click(accent: Bool = false) {
        sound.click(accent: accent)
    }

    /// One note after another.
    func sequence(_ midi: [Int], gap: Double = 0.42) {
        run {
            for m in midi {
                self.sound.playNote(midi: Int32(m))
                try await pause(gap * self.pace)
            }
        }
    }

    /// Strummed together.
    func together(_ midi: [Int]) {
        task?.cancel()
        sound.strum(midiNotes: midi.sorted().kotlin)
    }

    /// Several chords, strummed one after another.
    func strums(_ chords: [[Int]], gap: Double = 1.4) {
        run {
            for chord in chords {
                self.sound.strum(midiNotes: chord.sorted().kotlin)
                try await pause(gap * self.pace)
            }
        }
    }

    /// [first] on its own, then [second] on its own, then both together.
    func thenTogether(_ first: Int, _ second: Int) {
        run {
            self.sound.playNote(midi: Int32(first)); try await pause(0.6 * self.pace)
            self.sound.playNote(midi: Int32(second)); try await pause(0.8 * self.pace)
            self.sound.strum(midiNotes: [first, second].sorted().kotlin)
        }
    }

    func stop() {
        task?.cancel()
        sound.stop()
    }

    /// Cancelling the task makes the next pause throw, which ends the loop.
    private func run(_ body: @escaping @MainActor () async throws -> Void) {
        task?.cancel()
        task = Task { @MainActor in try? await body() }
    }
}

private func pause(_ seconds: Double) async throws {
    try await Task.sleep(nanoseconds: UInt64(seconds * 1_000_000_000))
}

/// A paragraph of lesson text. Takes a plain string, or a Text built from parts (for a bold word).
struct BodyText: View {
    let text: Text
    init(_ string: String) { text = Text(string) }
    init(_ text: Text) { self.text = text }

    var body: some View {
        text.font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.9))
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// A bold word inside a BodyText.
func strong(_ string: String) -> Text { Text(string).font(AppFont.make(15, weight: 700)) }

struct SmallText: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct HeadingText: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text).font(AppFont.title).foregroundStyle(Stage.text)
    }
}

/// A see-through panel, tighter than GlassPanel so necks get more width.
struct LessonPanel<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) { content }
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Stage.glass, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).strokeBorder(Stage.glassBorder))
    }
}

/// A play button. [highlighted] gives it the gold border, for the one most worth pressing.
struct PlayButton: View {
    let title: String
    var highlighted: Bool = false
    let action: () -> Void

    init(_ title: String, highlighted: Bool = false, action: @escaping () -> Void) {
        self.title = title
        self.highlighted = highlighted
        self.action = action
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Image(systemName: "play.fill").font(.system(size: 10))
                Text(title).font(AppFont.label).multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .foregroundStyle(Stage.text)
            .padding(.horizontal, 10)
            .padding(.vertical, 6)
            .frame(maxWidth: .infinity, minHeight: 46)
            .background(Stage.glass, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .strokeBorder(highlighted ? Stage.root : Stage.glassBorder, lineWidth: highlighted ? 2 : 1)
            )
        }
        .buttonStyle(.plain)
    }
}

/// A full-width outlined button, for things that aren't sounds, e.g. "Clear".
struct OutlineButton: View {
    let title: String
    let action: () -> Void

    init(_ title: String, action: @escaping () -> Void) {
        self.title = title
        self.action = action
    }

    var body: some View {
        Button(action: action) {
            Text(title).font(AppFont.label).foregroundStyle(Stage.text)
                .frame(maxWidth: .infinity, minHeight: 46)
                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).strokeBorder(Stage.glassBorder))
        }
        .buttonStyle(.plain)
    }
}

/// A row of choices that wraps onto more lines when it runs out of room; the selected one is solid white.
struct Chips<T: Equatable>: View {
    let options: [T]
    let selected: T
    let label: (T) -> String
    let onSelect: (T) -> Void

    var body: some View {
        FlowLayout(spacing: 6) {
            ForEach(Array(options.enumerated()), id: \.offset) { _, option in
                let on = option == selected
                Button {
                    Haptics.pick()
                    onSelect(option)
                } label: {
                    Text(label(option))
                        .font(AppFont.label)
                        .foregroundStyle(on ? Stage.onAccent : Stage.text)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .background(on ? Stage.accent : Color.clear, in: Capsule())
                        .overlay(Capsule().strokeBorder(on ? Color.clear : Stage.glassBorder))
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
    }
}

/// Lays its children out left to right, starting a new line when the next one doesn't fit.
/// SwiftUI has no built-in wrapping row, so this is a small custom Layout (iOS 16 and later).
struct FlowLayout: Layout {
    var spacing: CGFloat = 6

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .infinity
        var x: CGFloat = 0, y: CGFloat = 0, rowHeight: CGFloat = 0, widest: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > 0 && x + size.width > maxWidth {
                y += rowHeight + spacing
                x = 0
                rowHeight = 0
            }
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
            widest = max(widest, x - spacing)
        }
        return CGSize(width: proposal.width ?? widest, height: y + rowHeight)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX, y = bounds.minY, rowHeight: CGFloat = 0
        for view in subviews {
            let size = view.sizeThatFits(.unspecified)
            if x > bounds.minX && x + size.width > bounds.maxX {
                y += rowHeight + spacing
                x = bounds.minX
                rowHeight = 0
            }
            view.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(size))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
        }
    }
}

/// A coloured round badge with a short label, e.g. "b3".
struct LabelBadge: View {
    let label: String
    var size: CGFloat = 28
    var shown: String? = nil

    var body: some View {
        let (bg, fg) = Stage.colours(forLabel: label)
        Text(shown ?? label)
            .font(AppFont.make(size * 0.45, weight: 700))
            .foregroundStyle(fg)
            .frame(width: size, height: size)
            .background(bg, in: Circle())
    }
}

/// A badge followed by a line of text.
struct KeyLine: View {
    let label: String
    let text: String
    var shown: String? = nil

    init(_ label: String, _ text: String, shown: String? = nil) {
        self.label = label
        self.text = text
        self.shown = shown
    }

    var body: some View {
        HStack(spacing: 10) {
            LabelBadge(label: label, shown: shown)
            Text(text).font(AppFont.bodySmall).foregroundStyle(Stage.text)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
        }
    }
}

/// A chord as one row: its symbol, its recipe as badges, and its notes. Tap to hear it.
struct RecipeRow: View {
    let chord: Chord
    var highlighted: Bool = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 0) {
                Text(chord.symbol).font(AppFont.title).foregroundStyle(Stage.text)
                    .frame(width: 56, alignment: .leading)
                HStack(spacing: 4) {
                    ForEach(learning.recipe(chord: chord), id: \.self) { LabelBadge(label: $0, size: 26) }
                }
                .frame(width: 124, alignment: .leading)
                Text(learning.notes(chord: chord).joined(separator: " "))
                    .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(highlighted ? Stage.faint : Color.clear, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .strokeBorder(highlighted ? Stage.root : Stage.glassBorder, lineWidth: highlighted ? 2 : 1)
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .animation(.easeOut(duration: 0.12), value: highlighted)
    }
}
