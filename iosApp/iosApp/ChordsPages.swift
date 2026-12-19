import SwiftUI
import PickAndPenCore

// The Chords lesson, matching ChordsLesson.kt in the Compose app. It builds on Intervals: a chord is a
// root plus a few intervals stacked on it, and every dot on a chart is labelled with its job.
// Nothing to pass or fail.

let chordsTitles = [
    "Take apart a chord you know",
    "Where the three notes come from",
    "The name is the recipe",
    "Change one note, change the chord",
    "Three moves that work on any chord",
    "Build it from the root",
    "Same chord, many places",
    "Hear it in a song",
]

struct ChordsPage: View {
    let page: Int
    let player: LessonPlayer
    let leftHanded: Bool
    let onOpenCompose: () -> Void

    var body: some View {
        switch page {
        case 0: TakeApart(player: player, leftHanded: leftHanded)
        case 1: NotesFromRoot(player: player, leftHanded: leftHanded)
        case 2: NameIsTheRecipe(player: player)
        case 3: ChangeOneNote(player: player, leftHanded: leftHanded)
        case 4: ThreeMovesPage(player: player, leftHanded: leftHanded)
        case 5: BuildFromRoot(player: player, leftHanded: leftHanded)
        case 6: ManyPlaces(player: player, leftHanded: leftHanded)
        default: HearItInASong(onOpenCompose: onOpenCompose)
        }
    }
}

private func chord(_ root: String, _ quality: ChordQuality) -> Chord {
    learning.chord(root: root, quality: quality)
}

/// The chord's recipe as badges, root first.
private struct RecipeBadges: View {
    let chord: Chord

    var body: some View {
        HStack(spacing: 4) {
            ForEach(learning.recipe(chord: chord), id: \.self) { LabelBadge(label: $0, size: 26) }
        }
    }
}

private struct TakeApart: View {
    let player: LessonPlayer
    let leftHanded: Bool
    private let e = learning.openShape(symbol: "E")

    var body: some View {
        BodyText("This is open E. Instead of finger numbers, every dot shows the job its note does in the chord.")
        LessonPanel {
            HStack(spacing: 14) {
                ChordChartView(shape: e, leftHanded: leftHanded) { string in
                    if let note = e.notes.first(where: { Int($0.string) == string }) { player.note(Int(note.midi)) }
                }
                VStack(alignment: .leading, spacing: 6) {
                    ForEach(Array(e.notes.enumerated()), id: \.offset) { _, note in
                        HStack(spacing: 8) {
                            Text(stringName(Int(note.string))).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                                .frame(width: 14, alignment: .leading)
                            LabelBadge(label: note.label, size: 24)
                            // Spelled the way the chord spells it: G# in E, not Ab.
                            Text(learning.noteFor(chord: e.chord, label: note.label) ?? noteName(Int(note.midi)))
                                .font(AppFont.titleMedium).foregroundStyle(Stage.text)
                        }
                    }
                }
            }
        }
        BodyText(Text("Six strings, but only ") + strong("three notes") + Text(": E, G# and B. The rest are the same notes again, higher or lower."))
        HStack(spacing: 8) {
            PlayButton("Each string") { player.sequence(e.midi.ints, gap: 0.32) }
            PlayButton("Only the three", highlighted: true) { player.together([40, 47, 56]) }
        }
        SmallText("Tap any string on the chart to hear it alone. \"Only the three\" plays just E, G# and B together, and it's still E.")
    }
}

private struct NotesFromRoot: View {
    let player: LessonPlayer
    let leftHanded: Bool
    private let e = learning.openShape(symbol: "E")
    private let from = OpenEFromRoot.shared
    @State private var count = OpenEFromRoot.shared.counts.first!
    @State private var picked: Int?

    var body: some View {
        let frets = Int(count.frets)
        BodyText("Open E has three notes: E, G# and B. You can work out each one from the root, using the distances from Intervals.")
        SmallText("First on one string. The root is the open low E.")
        Chips(options: from.counts, selected: count, label: { "The \($0.label)" }) {
            count = $0
            player.sequence([midiAt(0, 0), midiAt(0, Int($0.frets))], gap: 0.6)
        }
        LessonPanel {
            NeckView(strings: [0], frets: 8, dots: [labelledDot(0, 0, "R", shown: "E"), labelledDot(0, frets, count.label, shown: count.note)],
                     leftHanded: leftHanded, arcs: [NeckArc(string: 0, from: 0, to: frets, label: "\(frets) frets")]) { s, f in
                player.note(midiAt(s, f))
            }
            BodyText(count.text)
        }
        PlayButton("Root, then the \(count.label)", highlighted: true) { player.sequence([midiAt(0, 0), midiAt(0, frets)], gap: 0.6) }
        SmallText("F# and G# are the in-between notes, like the in-between frets. More on that in Keys.")
        BodyText("Now the open E shape, string by string. Tap a row to find that string on the chart and hear it.")
        LessonPanel {
            ChordChartView(shape: e, leftHanded: leftHanded, ringed: picked.map { [$0] } ?? []) { string in
                pick(from.rows[string])
            }
            .frame(maxWidth: .infinity)
            ForEach(Array(from.rows.enumerated()), id: \.offset) { _, row in
                Button { pick(row) } label: {
                    HStack(alignment: .top, spacing: 10) {
                        LabelBadge(label: row.label, size: 26)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("\(row.note) · \(row.where)").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                            Text(row.how).font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, 8)
                    .padding(.vertical, 6)
                    .background(picked == Int(row.string) ? Stage.faint : .clear, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                }
                .buttonStyle(.plain)
            }
        }
        BodyText("So a major chord is a root, the note 4 frets above it and the note 7 frets above it. Try it from A: A, C# and E.")
        PlayButton("A, C# and E", highlighted: true) { player.together(from.fromA.map { Int(truncating: $0) }) }
    }

    private func pick(_ row: OpenEFromRoot.StringRow) {
        picked = Int(row.string)
        player.note(midiAt(Int(row.string), Int(row.fret)))
    }
}

private struct NameIsTheRecipe: View {
    let player: LessonPlayer

    private static let rows: [(symbol: String, quality: ChordQuality)] = [
        ("E", .major), ("Em", .minor), ("E7", .dominant7), ("Em7", .minor7),
    ]

    var body: some View {
        BodyText("A chord's name tells you what's in it. The letter is the root. Whatever follows says which intervals to stack on it.")
        LessonPanel {
            ForEach(Self.rows.indices, id: \.self) { i in
                RecipeRow(chord: chord("E", Self.rows[i].quality)) { player.together(learning.openShape(symbol: Self.rows[i].symbol).midi.ints) }
            }
            SmallText("Tap a row to hear it.")
        }
        LessonPanel {
            KeyLine("3", "No mark: a 3, 4 frets above the root. That makes it major.")
            KeyLine("b3", "\"m\": the 3 drops a fret and becomes a b3. Minor.")
            KeyLine("b7", "\"7\": add a b7, 10 frets above the root.")
        }
        SmallText("You already know every one of these distances from Intervals. Later, Advanced Chords adds rows like maj7 and sus4, each with the one new interval it needs.")
    }
}

private struct ChangeOneNote: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var picked = 0
    @State private var lifted = false
    private let lift = LiftAFinger.shared

    /// Each shape, and the string whose finger moved to get there from E.
    private let shapes: [(shape: ChartShape, moved: Set<Int>)] = [
        (learning.openShape(symbol: "E"), []),
        (learning.openShape(symbol: "Em"), [3]),
        (learning.openShape(symbol: "E7"), [2]),
    ]

    var body: some View {
        let shape = shapes[picked].shape
        let g = Int(lift.G_STRING)
        BodyText(lift.INTRO)
        SmallText("First, one string on its own: the G string.")
        LessonPanel {
            NeckView(strings: [g], frets: 4, dots: [lifted ? labelledDot(g, 0, "b3", shown: "G") : labelledDot(g, 1, "3", shown: "G#")],
                     leftHanded: leftHanded) { s, f in player.note(midiAt(s, f)) }
            HStack(spacing: 8) {
                PlayButton("Held: G#", highlighted: !lifted) { lifted = false; player.note(midiAt(g, 1)) }
                PlayButton("Lifted: G", highlighted: lifted) { lifted = true; player.note(midiAt(g, 0)) }
            }
            SmallText(lifted ? lift.LIFTED_TEXT : lift.HELD_TEXT)
        }
        BodyText("Now the whole chord. Pick E, Em or E7. The dashed ring shows the string whose finger lifted.")
        Chips(options: Array(shapes.indices), selected: picked, label: { shapes[$0].shape.symbol }) {
            picked = $0
            player.together(shapes[$0].shape.midi.ints)
        }
        LessonPanel {
            HStack(spacing: 14) {
                ChordChartView(shape: shape, leftHanded: leftHanded, ringed: shapes[picked].moved)
                VStack(alignment: .leading, spacing: 8) {
                    Text(shape.symbol).font(AppFont.headline).foregroundStyle(Stage.text)
                    RecipeBadges(chord: shape.chord)
                    SmallText(learning.notes(chord: shape.chord).joined(separator: " "))
                }
            }
        }
        LessonPanel {
            ForEach(lift.beforeAfter[picked], id: \.self) { BodyText($0) }
        }
        PlayButton("Play E, Em, E7", highlighted: true) { player.strums(shapes.map { $0.shape.midi.ints }) }
        LessonPanel {
            Text(lift.TAKEAWAY).font(AppFont.titleMedium).foregroundStyle(Stage.root)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

private let roots = ["A", "C", "D", "E", "G"]
private let recipes: [(quality: ChordQuality, name: String)] = [(.major, "Major"), (.minor, "Minor"), (.dominant7, "7"), (.minor7, "m7")]

private struct BuildFromRoot: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var root = "A"
    @State private var recipe = 1 // Minor
    /// What you're holding: at most one fret per string, like a real hand.
    @State private var held: [Int: Int] = [:]

    private var target: Chord { chord(root, recipes[recipe].quality) }

    private var heldMidi: [Int] { held.map { midiAt($0.key, $0.value) } }

    var body: some View {
        GuidedAMinor(player: player, leftHanded: leftHanded)
        Text("Now try your own").font(AppFont.title).foregroundStyle(Stage.text)
        BodyText("Pick a root and a recipe. Every note you need lights up. \(GuidedBuild.shared.TRY_YOUR_OWN)")
        Chips(options: roots, selected: root, label: { $0 }) {
            root = $0
            held = [:]
        }
        Chips(options: Array(recipes.indices), selected: recipe, label: { recipes[$0].name }) {
            recipe = $0
            held = [:]
        }
        LessonPanel {
            NeckView(strings: Array(0...5), frets: 7, dots: chordDots(target, held: held), leftHanded: leftHanded) { s, f in
                player.note(midiAt(s, f))
                if held[s] == f { held[s] = nil } else { held[s] = f }
            }
            SmallText("\(target.symbol): \(learning.recipe(chord: target).joined(separator: " ")), the notes \(learning.notes(chord: target).joined(separator: ", ")).")
        }
        LessonPanel {
            if let named = learning.nameHeld(midi: heldMidi.kotlin) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 2) {
                        SmallText("You're holding")
                        Text("\(named.notes.joined(separator: " ")) · \(named.recipe.joined(separator: " "))")
                            .font(AppFont.titleMedium).foregroundStyle(Stage.text)
                    }
                    Spacer()
                    VStack(alignment: .trailing, spacing: 2) {
                        Text("That's").font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                        Text(named.name ?? "not one of these yet").font(AppFont.title).foregroundStyle(Stage.root)
                            .multilineTextAlignment(.trailing)
                    }
                }
                if named.name == nil {
                    SmallText("The lowest note is heard as the root. Try putting \(root) lowest.")
                }
            } else {
                BodyText("Tap the dots you'd like to hold. They'll stay lit.")
            }
            // Only once something is held: with nothing held they'd have nothing to play or clear.
            if !held.isEmpty {
                HStack(spacing: 8) {
                    PlayButton("Hear it", highlighted: held.count >= 3) { player.together(heldMidi) }
                    OutlineButton("Clear") { held = [:] }
                }
            }
        }
    }
}

/// A before and after pair of charts, the moved string ringed on the after.
private struct BeforeAfter: View {
    let change: ThreeMoves.Change
    let leftHanded: Bool

    var body: some View {
        HStack(spacing: 10) {
            VStack(spacing: 6) {
                Text(change.from).font(AppFont.title).foregroundStyle(Stage.text)
                ChordChartView(shape: learning.openShape(symbol: change.from), leftHanded: leftHanded, width: 130)
            }
            .frame(maxWidth: .infinity)
            Text("→").font(AppFont.title).foregroundStyle(Stage.subtleText)
            VStack(spacing: 6) {
                Text(change.to).font(AppFont.title).foregroundStyle(Stage.text)
                ChordChartView(shape: learning.openShape(symbol: change.to), leftHanded: leftHanded, width: 130,
                               ringed: [Int(change.string)])
            }
            .frame(maxWidth: .infinity)
        }
    }
}

private struct ThreeMovesPage: View {
    let player: LessonPlayer
    let leftHanded: Bool
    private let moves = ThreeMoves.shared
    @State private var moveIndex = 0
    @State private var changeIndex = 0

    var body: some View {
        let move = moves.moves[moveIndex]
        let change = move.changes[min(changeIndex, move.changes.count - 1)]
        BodyText(moves.INTRO)
        Chips(options: Array(moves.moves.indices), selected: moveIndex, label: { "\($0 + 1). \(moves.moves[$0].title)" }) {
            moveIndex = $0
            changeIndex = 0
        }
        LessonPanel {
            Text(move.rule).font(AppFont.titleMedium).foregroundStyle(Stage.root)
                .fixedSize(horizontal: false, vertical: true)
            Chips(options: Array(move.changes.indices), selected: changeIndex, label: { move.changes[$0].name }) {
                changeIndex = $0
                hear(move.changes[$0])
            }
            BeforeAfter(change: change, leftHanded: leftHanded)
            BodyText(change.text)
        }
        PlayButton("Hear \(change.from), then \(change.to)", highlighted: true) { hear(change) }
        Text("Rules of thumb").font(AppFont.title).foregroundStyle(Stage.text)
        LessonPanel {
            BodyText(moves.KEEP_THE_BASS)
            BodyText(moves.NO_ROOM)
            BeforeAfter(change: moves.noRoom, leftHanded: leftHanded)
            PlayButton("Hear C, then C7") { hear(moves.noRoom) }
            BodyText(moves.LIFT_OR_MOVE)
        }
    }

    private func hear(_ c: ThreeMoves.Change) {
        player.strums([learning.openShape(symbol: c.from).midi.ints, learning.openShape(symbol: c.to).midi.ints])
    }
}

/// Every spot in the first 7 frets doing one of `shown` jobs in `target`. Notes you're not holding fade once any are.
private func chordDots(_ target: Chord, held: [Int: Int], shown: [String]? = nil) -> [NeckDot] {
    var dots: [NeckDot] = []
    for s in 0...5 {
        for f in 0...7 {
            guard let label = learning.jobOf(chord: target, midi: Int32(midiAt(s, f))) else { continue }
            if let shown, !shown.contains(label) { continue }
            let (bg, fg) = Stage.colours(forLabel: label)
            let dim = !held.isEmpty && held[s] != f
            dots.append(NeckDot(string: s, fret: f, label: label, colour: dim ? bg.opacity(0.3) : bg, textColour: dim ? fg.opacity(0.5) : fg))
        }
    }
    return dots
}

/// A minor built one job at a time, before the free version. Nothing is marked wrong.
private struct GuidedAMinor: View {
    let player: LessonPlayer
    let leftHanded: Bool
    private let guide = GuidedBuild.shared
    private let am = chord(GuidedBuild.shared.ROOT, .minor)
    @State private var step = 0
    @State private var held: [Int: Int] = [:]

    var body: some View {
        let steps = guide.steps
        let current = steps[step]
        let last = steps.count - 1
        BodyText("Let's build one together first: A minor, one job at a time.")
        Chips(options: Array(steps.indices), selected: step, label: { steps[$0].title }) { step = $0 }
        LessonPanel {
            NeckView(strings: Array(0...5), frets: 7, dots: chordDots(am, held: held, shown: current.shown), leftHanded: leftHanded) { s, f in
                player.note(midiAt(s, f))
                if held[s] == f { held[s] = nil } else { held[s] = f }
            }
            BodyText(current.text)
            if step == last {
                HStack(spacing: 14) {
                    ChordChartView(shape: learning.openShape(symbol: "Am"), leftHanded: leftHanded)
                        .frame(width: 130)
                    SmallText("The open Am chart. Same notes, same jobs.")
                }
            }
        }
        HStack(spacing: 8) {
            if step < last {
                OutlineButton("Next step") { step += 1 }
            } else {
                PlayButton("Hear it", highlighted: true) {
                    let notes = held.isEmpty
                        ? guide.suggested.map { midiAt(Int(truncating: $0.key), Int(truncating: $0.value)) }
                        : held.map { midiAt($0.key, $0.value) }
                    player.together(notes)
                }
            }
            if !held.isEmpty { OutlineButton("Clear") { held = [:] } }
        }
    }
}

private struct ManyPlaces: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var picked = 0

    private static let a = chord("A", .major)
    private let shapes: [(shape: ChartShape, base: Int, name: String)] = [
        (learning.openShape(symbol: "A"), 1, "Open"),
        (learning.shape(chord: ManyPlaces.a, frets: [5, 7, 7, 6, 5, 5].kotlin), 5, "5th fret"),
        (learning.shape(chord: ManyPlaces.a, frets: [-1, 12, 14, 14, 14, 12].kotlin), 12, "12th fret"),
    ]

    var body: some View {
        let current = shapes[picked]
        BodyText("A major isn't one shape. It's A, C# and E wherever you can reach them. Step along the neck and hear that they're all A.")
        Chips(options: Array(shapes.indices), selected: picked, label: { shapes[$0].name }) {
            picked = $0
            player.together(shapes[$0].shape.midi.ints)
        }
        LessonPanel {
            HStack(spacing: 14) {
                ChordChartView(shape: current.shape, leftHanded: leftHanded, baseFret: current.base)
                VStack(alignment: .leading, spacing: 6) {
                    Text("A").font(AppFont.headline).foregroundStyle(Stage.text)
                    SmallText(current.shape.spaced)
                    SmallText(current.base == 1 ? "Open position" : "Starts at fret \(current.base)")
                }
            }
        }
        PlayButton("Play all three", highlighted: true) { player.strums(shapes.map { $0.shape.midi.ints }) }
        SmallText("A dashed outline is a barre: one finger laid flat across those strings, pressing them all at once. That's how a shape with six dots needs only three or four fingers.")
        BodyText("Look at the labels, not the shapes. Each one has the R in the bass, a 5 above it, and the 3 tucked in the middle.")
        SmallText("Higher up, the same chord sounds brighter and tighter. Pick the one that suits the song, or the one closest to where your hand already is.")
    }
}

private struct HearItInASong: View {
    @EnvironmentObject private var model: AppModel
    let onOpenCompose: () -> Void
    private let inKey = InAKey.shared
    @State private var outsider = false
    @State private var picked: Int?

    var body: some View {
        let symbols = inKey.loop.map { outsider && $0 == inKey.REPLACES ? inKey.OUTSIDER : $0 }
        let loop = symbols.map { inKey.chord(symbol: $0) }
        let looping = model.loop != nil
        // The chord whose notes the strip shows: the one playing, else the one tapped.
        let shownIndex = model.playingBar ?? picked
        let shown = shownIndex.map { loop[$0] }
        let keyNotes = Set(inKey.key.scale.map { $0.name })
        let chordNotes = shown.map { Set($0.notes.map { $0.name }) }
        BodyText("A loop with the labels left on. Watch the middle badge as it plays.")
        LessonPanel {
            ForEach(Array(loop.enumerated()), id: \.offset) { i, c in
                RecipeRow(chord: c, highlighted: model.playingBar == i || (model.playingBar == nil && picked == i)) {
                    picked = i
                    model.sound.play(chord: c)
                }
            }
        }
        PlayButton(looping ? "Stop" : "Play the loop", highlighted: true) {
            if looping {
                model.sound.stop()
            } else {
                model.sound.loop(chords: loop, tempo: model.sound.pace.previewTempo(tempo: 84), pattern: learning.ringPattern())
            }
        }
        BodyText("Three of these chords have a 3. Am has a b3, and that's the bar where the loop turns darker.")
        BodyText(inKey.WHY_THESE)
        NoteStrip(names: Keys.shared.SHARP_NAMES,
                  lit: chordNotes.map { $0.intersection(keyNotes) } ?? keyNotes,
                  outside: chordNotes.map { $0.subtracting(keyNotes) } ?? Set(symbols.flatMap { inKey.outsideNotes(symbol: $0) }))
        SmallText(shown.map { "\($0.symbol): \($0.notes.map { $0.name }.joined(separator: " "))" }
                  ?? "The seven notes of C. Tap a chord, or play the loop, to see its three.")
        BodyText(inKey.NEIGHBOURS)
        PlayButton(outsider ? "Put G back" : "Swap in an outsider: F# for G") {
            outsider.toggle()
            model.sound.stop()
            picked = outsider ? inKey.loop.firstIndex(of: inKey.REPLACES) : nil
        }
        if outsider { BodyText(inKey.OUTSIDER_TEXT) }
        SmallText(inKey.NEXT)
        OutlineButton("Write with chords in Compose") {
            model.sound.stop()
            onOpenCompose()
        }
    }
}
