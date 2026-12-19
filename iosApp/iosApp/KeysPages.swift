import SwiftUI
import PickAndPenCore

// The Keys lesson, matching KeysLesson.kt in the Compose app: the 12 notes, how a key picks 7 of
// them, the chords that come out, what the numbers mean, and the same pattern from another root.
// Nothing to pass or fail.

let keysTitles = [
    "Twelve notes, then it repeats",
    "A key picks 7 of the 12",
    "Every note gets a chord",
    "Numbers instead of names",
    "Home and away",
    "Same pattern, new key",
]

/// The page of Keys that explains the numbers, opened from Compose.
let keysNumbersPage = 3

private let keys = Keys.shared
private var cMajor: Key { keys.keys[0] }

struct KeysPage: View {
    let page: Int
    let player: LessonPlayer
    let leftHanded: Bool

    var body: some View {
        switch page {
        case 0: TwelveNotes(player: player, leftHanded: leftHanded)
        case 1: PickSeven(player: player, leftHanded: leftHanded)
        case 2: EveryNoteGetsAChord(player: player)
        case 3: NumbersInsteadOfNames(player: player)
        case 4: HomeAndAway(player: player)
        default: NewKey(player: player)
        }
    }
}

/// A row of note names: `lit` ones bright, `outside` ones red, the rest faint.
struct NoteStrip: View {
    let names: [String]
    let lit: Set<String>
    var outside: Set<String> = []
    var fresh: Set<String> = []

    var body: some View {
        HStack(spacing: 3) {
            ForEach(Array(names.enumerated()), id: \.offset) { _, name in
                let (bg, fg): (Color, Color) = outside.contains(name) ? (Stage.flatSeventh, .white)
                    : fresh.contains(name) ? (Stage.fifth, .white)
                    : lit.contains(name) ? (Stage.root, Stage.onRoot) : (Stage.faint, Stage.subtleText)
                Text(name).font(AppFont.label).foregroundStyle(fg)
                    .lineLimit(1).minimumScaleFactor(0.6)
                    .frame(maxWidth: .infinity, minHeight: 34)
                    .background(bg, in: RoundedRectangle(cornerRadius: 8, style: .continuous))
            }
        }
    }
}

private func kindColour(_ kind: String) -> Color {
    switch kind {
    case "major": return Stage.third
    case "minor": return Stage.flatThird
    default: return Stage.wrongNote
    }
}

/// A tappable row: a big label, then smaller detail text.
private struct TapRow: View {
    let label: String
    let detail: String
    let colour: Color
    var selected = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 0) {
                Text(label).font(AppFont.title).foregroundStyle(colour).frame(width: 76, alignment: .leading)
                Text(detail).font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(selected ? Stage.faint : .clear, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous)
                .strokeBorder(selected ? colour : Stage.glassBorder, lineWidth: selected ? 2 : 1))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private func chordMidi(_ chord: Chord) -> [Int] { keys.midiOf(chord: chord).ints }
private func scaleNames(_ key: Key) -> [String] { key.scale.map { $0.name } }

private struct TwelveNotes: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var fret: Int?

    var body: some View {
        BodyText("Every fret is a different note. Walk up the low E string and count them.")
        LessonPanel {
            NeckView(strings: [0], frets: 12, dots: (0...12).map { f in
                let name = keys.nameAt(string: 0, fret: Int32(f))
                return f == fret ? labelledDot(0, f, "R", shown: name) : noteDot(0, f, name)
            }, leftHanded: leftHanded) { s, f in
                fret = f
                player.note(midiAt(s, f))
            }
            SmallText(fret.map { keys.fretText(string: 0, fret: Int32($0)) } ?? "Tap a fret to see its name.")
        }
        PlayButton("Play all 13", highlighted: true) { player.sequence((0...12).map { midiAt(0, $0) }, gap: 0.3) }
        BodyText(keys.TWELVE_INTRO)
        BodyText(keys.TWO_NAMES)
        BodyText(keys.NO_GAP)
    }
}

private struct PickSeven: View {
    let player: LessonPlayer
    let leftHanded: Bool

    var body: some View {
        let s = Int(keys.SCALE_STRING)
        let frets = keys.scaleFrets(key: cMajor, startFret: keys.SCALE_START).ints
        LessonPanel {
            NeckView(strings: [s], frets: 15,
                     dots: frets.enumerated().map { i, f in
                         i == 0 || i == 7 ? labelledDot(s, f, "R", shown: "C") : noteDot(s, f, keys.nameAt(string: Int32(s), fret: Int32(f)))
                     },
                     leftHanded: leftHanded,
                     arcs: zip(frets, frets.dropFirst()).map { NeckArc(string: s, from: $0, to: $1, label: "\($1 - $0)") }) { st, f in
                player.note(midiAt(st, f))
            }
            BodyText(keys.PICK_SEVEN)
        }
        PlayButton("Play C major", highlighted: true) { player.sequence(frets.map { midiAt(s, $0) }, gap: 0.36) }
        NoteStrip(names: keys.SHARP_NAMES, lit: Set(scaleNames(cMajor)))
        SmallText(keys.NO_SHARPS)
    }
}

private struct EveryNoteGetsAChord: View {
    let player: LessonPlayer
    @State private var picked = 0

    var body: some View {
        let chords = keys.chordsOf(key: cMajor)
        BodyText(keys.EVERY_OTHER)
        NoteStrip(names: scaleNames(cMajor), lit: Set(chords[picked].notes))
        LessonPanel {
            ForEach(Array(chords.enumerated()), id: \.offset) { i, c in
                TapRow(label: c.chord.symbol, detail: c.notes.joined(separator: " "), colour: kindColour(c.kind), selected: picked == i) {
                    picked = i
                    player.together(chordMidi(c.chord))
                }
            }
            SmallText("Tap a row to hear it, and see its notes among the seven.")
        }
        BodyText(keys.SEVEN_DECIDE)
        SmallText(keys.ODD_ONE)
    }
}

private struct NumbersInsteadOfNames: View {
    let player: LessonPlayer
    @State private var keyIndex = 0

    var body: some View {
        let key = keys.keys[keyIndex]
        BodyText(keys.NUMBERS_INTRO)
        LessonPanel {
            ForEach(Array(keys.chordsOf(key: cMajor).enumerated()), id: \.offset) { _, c in
                TapRow(label: c.numeral, detail: "\(c.chord.symbol) · \(c.kind)", colour: kindColour(c.kind)) {
                    player.together(chordMidi(c.chord))
                }
            }
        }
        BodyText(keys.CASE)
        BodyText(keys.TRAVEL)
        Chips(options: [0, 1], selected: keyIndex, label: { "In \(keys.keys[$0].tonic.name)" }) { keyIndex = $0 }
        LessonPanel {
            HStack(spacing: 12) {
                ForEach(Array(zip(keys.travelling, keys.travelIn(key: key))), id: \.0) { n, name in
                    VStack(spacing: 2) {
                        Text(n).font(AppFont.titleMedium).foregroundStyle(Stage.subtleText)
                        Text(name).font(AppFont.title).foregroundStyle(Stage.text)
                    }
                }
            }
        }
        PlayButton("Play I–V–vi–IV in \(key.tonic.name)", highlighted: true) {
            let chords = keys.chordsOf(key: key)
            player.strums(keys.travelling.map { n in chordMidi(chords.first { $0.numeral == n }!.chord) })
        }
        LessonPanel {
            BodyText("Two more marks you'll see in Compose.")
            BodyText(keys.SEVEN_MARK)
            BodyText(keys.FLAT_MARK)
            SmallText(keys.MINOR_HOME)
        }
    }
}

private struct HomeAndAway: View {
    let player: LessonPlayer

    var body: some View {
        let c = keys.chordsOf(key: cMajor)
        let midi = { (n: String) in chordMidi(c.first { $0.numeral == n }!.chord) }
        LessonPanel {
            HStack(spacing: 10) {
                ForEach(Array(c.prefix(6).enumerated()), id: \.offset) { _, k in
                    VStack(spacing: 2) {
                        Text(k.numeral).font(AppFont.titleMedium).foregroundStyle(kindColour(k.kind))
                        Text(k.chord.symbol).font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                    }
                    .frame(maxWidth: .infinity)
                }
            }
        }
        HStack(spacing: 8) {
            PlayButton("G, then C") { player.strums([midi("V"), midi("I")]) }
            PlayButton("F, then C") { player.strums([midi("IV"), midi("I")]) }
        }
        BodyText(keys.HOME)
        BodyText(keys.RELATIVE)
        PlayButton("C, F, G, C", highlighted: true) { player.strums(["I", "IV", "V", "I"].map(midi)) }
        SmallText(keys.COMPOSE_USES)
    }
}

private struct NewKey: View {
    let player: LessonPlayer
    @State private var keyIndex = 1

    var body: some View {
        let key = keys.keys[keyIndex]
        BodyText("Take the same steps, 2 2 1 2 2 2 1, from a different note.")
        Chips(options: Array(keys.keys.indices), selected: keyIndex, label: { "\(keys.keys[$0].tonic.name) major" }) {
            keyIndex = $0
            player.sequence(keys.midiOf(key: keys.keys[$0]).ints, gap: 0.3)
        }
        let fresh = Set(keys.addedIn(key: key))
        let row = keys.fromRoot(key: key)
        LessonPanel {
            SectionLabel(keys.COMPARED_WITH_C)
            NoteStrip(names: keys.SHARP_NAMES, lit: Set(scaleNames(key)), fresh: fresh)
            SmallText(keys.addedText(key: key))
            SectionLabel(keys.startingFrom(key: key))
            NoteStrip(names: row, lit: Set(row), fresh: fresh)
            // Each step sits between the two notes it joins: half a box in from each end.
            GeometryReader { geo in
                let cell = geo.size.width / 8
                HStack(spacing: 0) {
                    ForEach(Array(keys.STEPS.split(separator: " ").enumerated()), id: \.offset) { _, step in
                        Text(String(step)).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText).frame(width: cell)
                    }
                }
                .padding(.leading, cell / 2)
            }
            .frame(height: 18)
            BodyText(keys.keyText(key: key))
        }
        PlayButton("Play \(key.tonic.name) major", highlighted: true) { player.sequence(keys.midiOf(key: key).ints, gap: 0.3) }
        BodyText(keys.SAME_PATTERN)
    }
}
