import SwiftUI
import PickAndPenCore

// The Intervals lesson, one view per page, matching IntervalsLesson.kt in the Compose app.
// Nothing here is marked right or wrong: every page is something to tap, hear and look at.

let intervalsTitles = [
    "One fret is one step",
    "An interval is a distance",
    "The distances that matter",
    "Intervals go both ways",
    "How the strings connect",
    "Counting onto the next string",
    "The one exception: G to B",
    "Stack them, and you have a chord",
]

struct IntervalsPage: View {
    let page: Int
    let player: LessonPlayer
    let leftHanded: Bool

    var body: some View {
        switch page {
        case 0: OneFretOneStep(player: player, leftHanded: leftHanded)
        case 1: IntervalIsADistance(player: player, leftHanded: leftHanded)
        case 2: DistancesThatMatter(player: player, leftHanded: leftHanded)
        case 3: BothWays(player: player, leftHanded: leftHanded)
        case 4: HowStringsConnect(player: player, leftHanded: leftHanded)
        case 5: CountOntoNextString(player: player, leftHanded: leftHanded)
        case 6: GToBException(player: player, leftHanded: leftHanded)
        default: StackThem(player: player, leftHanded: leftHanded)
        }
    }
}

private let lowE = 0
private let songs = IntervalSongs.shared

private struct OneFretOneStep: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var tapped: Int?

    var body: some View {
        BodyText("Play the low E string open, then walk toward the body one fret at a time.")
        LessonPanel {
            let dots = (0...12).map { f -> NeckDot in
                let name = noteName(midiAt(lowE, f))
                return f == 0 || f == 12 || f == tapped ? labelledDot(lowE, f, "R", shown: name) : noteDot(lowE, f, name)
            }
            NeckView(strings: [lowE], frets: 12, dots: dots, leftHanded: leftHanded,
                     arcs: [NeckArc(string: lowE, from: 0, to: 12, label: "12 frets")]) { _, f in
                tapped = f
                player.note(midiAt(lowE, f))
            }
            SmallText(tapped.map { "Fret \($0): \(noteName(midiAt(lowE, $0))). Tap any fret to hear it." } ?? "Tap any fret to hear it.")
        }
        BodyText(Text("Every fret raises the note by the smallest step there is. Twelve steps later you're back on E, just higher. That's an ") + strong("octave") + Text("."))
        HStack(spacing: 8) {
            PlayButton("Walk up the string", highlighted: true) { player.sequence((0...12).map { midiAt(lowE, $0) }, gap: 0.26) }
            PlayButton("Open, then 12th") { player.sequence([midiAt(lowE, 0), midiAt(lowE, 12)], gap: 0.7) }
        }
        SmallText("Sharps (#) and flats (b) are the in-between steps. There's no in-between from B to C or from E to F, so those are only one fret apart.")
    }
}

private struct IntervalIsADistance: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var root = 5
    @State private var other = 9
    @State private var placing = "Other note"

    var body: some View {
        let distance = other - root
        let gap = abs(distance)
        let low = min(root, other)
        let high = max(root, other)
        BodyText("Put a root anywhere, then another note, and see how far apart they are.")
        Chips(options: ["Root", "Other note"], selected: placing, label: { "Tap to place: \($0)" }) { placing = $0 }
        LessonPanel {
            NeckView(
                strings: [lowE], frets: 12,
                dots: [
                    labelledDot(lowE, root, "R", shown: noteName(midiAt(lowE, root))),
                    labelledDot(lowE, other, distance == 0 ? "R" : distanceLabel(gap), shown: noteName(midiAt(lowE, other))),
                ],
                leftHanded: leftHanded,
                arcs: distance != 0 ? [NeckArc(string: lowE, from: low, to: high, label: "\(gap) frets")] : []
            ) { _, f in
                if placing == "Root" { root = f } else { other = f }
                player.note(midiAt(lowE, f))
            }
        }
        LessonPanel {
            Text(songs.heading(distance: Int32(distance))).font(AppFont.display).foregroundStyle(Stage.text)
            if distance != 0 { SmallText(songs.detail(frets: Int32(gap))) }
            let from = noteName(midiAt(lowE, root))
            let to = noteName(midiAt(lowE, other))
            BodyText(distance == 0 ? "Both notes are the same." : "From \(from) \(distance < 0 ? "down" : "up") to \(to).")
            if let like = songs.soundsLike(frets: Int32(gap), down: distance < 0) { BodyText(like) }
            HStack(spacing: 8) {
                // The root first, so a note below it is heard as a jump down.
                PlayButton("One, then the other", highlighted: true) { player.sequence([midiAt(lowE, root), midiAt(lowE, other)], gap: 0.6) }
                PlayButton("Together") { player.together([midiAt(lowE, low), midiAt(lowE, high)]) }
            }
        }
        BodyText("Now move the root and keep the same gap. Different notes, the same sound. An interval is the distance, wherever you play it.")
        SmallText(songs.LABELS)
    }
}

private struct DistancesThatMatter: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var interval = FirstInterval.third
    private let root = 3 // G on the low E

    var body: some View {
        let frets = Int(interval.frets)
        let target = root + frets
        let isThird = interval == FirstInterval.third
        let isFlatThird = interval == FirstInterval.flatThird
        BodyText("A handful of distances do most of the work in music. Pick one and hear it over the same root, a G.")
        Chips(options: learning.firstIntervals(), selected: interval, label: { $0.title }) {
            interval = $0
            player.thenTogether(midiAt(lowE, root), midiAt(lowE, root + Int($0.frets)))
        }
        LessonPanel {
            // A dashed ring where the other kind of third would be, one fret away.
            let ghost: [NeckDot] = isThird ? [NeckDot(string: lowE, fret: root + 3, label: "", colour: Stage.flatThird, ghost: true)]
                : isFlatThird ? [NeckDot(string: lowE, fret: root + 4, label: "", colour: Stage.third, ghost: true)]
                : []
            NeckView(strings: [lowE], frets: 15,
                     dots: ghost + [labelledDot(lowE, root, "R"), labelledDot(lowE, target, interval.label)],
                     leftHanded: leftHanded,
                     arcs: [NeckArc(string: lowE, from: root, to: target, label: "\(frets) frets")])
        }
        LessonPanel {
            HeadingText(interval.title)
            SmallText(interval.aboveRoot)
            BodyText(interval.sound)
            if isThird || isFlatThird {
                SmallText("The dashed ring is where the \(isThird ? "b3" : "3") would be, one fret away. Flip between them and listen.")
            }
            HStack(spacing: 8) {
                PlayButton("Root, then the \(interval.label)", highlighted: true) { player.sequence([midiAt(lowE, root), midiAt(lowE, target)], gap: 0.6) }
                PlayButton("Together") { player.together([midiAt(lowE, root), midiAt(lowE, target)]) }
            }
        }
        SmallText("Your words for the sound are as good as ours. There's no right answer here, only what you hear.")
    }
}

/// The same distance up and down from the same note, E: one name, two sounds, two songs.
private struct BothWays: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var frets = 3

    var body: some View {
        let e = midiAt(lowE, 0)
        let label = distanceLabel(frets)
        BodyText(songs.BOTH_WAYS)
        Chips(options: songs.distances.map { Int(truncating: $0) }, selected: frets, label: { songs.title(frets: Int32($0)) }) {
            frets = $0
            player.sequence([e, e + $0], gap: 0.6)
        }
        LessonPanel {
            SectionLabel(songs.UP_FROM_E)
            NeckView(strings: [lowE], frets: 12,
                     dots: [labelledDot(lowE, 0, "R", shown: "E"), labelledDot(lowE, frets, label, shown: noteName(e + frets))],
                     leftHanded: leftHanded,
                     arcs: [NeckArc(string: lowE, from: 0, to: frets, label: "\(frets) frets")])
            if let like = songs.soundsLike(frets: Int32(frets), down: false) { BodyText(like) }
            PlayButton("E, then up \(learning.distanceName(frets: Int32(frets)))", highlighted: true) { player.sequence([e, e + frets], gap: 0.6) }
        }
        LessonPanel {
            SectionLabel(songs.DOWN_FROM_E)
            NeckView(strings: [lowE], frets: 12,
                     dots: [labelledDot(lowE, 12, "R", shown: "E"), labelledDot(lowE, 12 - frets, label, shown: noteName(e + 12 - frets))],
                     leftHanded: leftHanded,
                     arcs: [NeckArc(string: lowE, from: 12 - frets, to: 12, label: "\(frets) frets")])
            if let like = songs.soundsLike(frets: Int32(frets), down: true) { BodyText(like) }
            PlayButton("E, then down \(learning.distanceName(frets: Int32(frets)))") { player.sequence([e + 12, e + 12 - frets], gap: 0.6) }
        }
    }
}

private struct HowStringsConnect: View {
    let player: LessonPlayer
    let leftHanded: Bool
    // The spot you tapped. Its twin on the other string is worked out from it.
    @State private var string = 0
    @State private var fret = 5

    /// The same note on the other string: 5 frets back toward the nut on A, or 5 toward the body on E.
    private var partner: (Int, Int)? {
        if string == lowE { return fret >= 5 ? (1, fret - 5) : nil }
        return (lowE, fret + 5)
    }

    private func dots(_ name: String) -> [NeckDot] {
        var dots = [labelledDot(string, fret, "R", shown: name)]
        if let twin = partner { dots.append(labelledDot(twin.0, twin.1, "R", shown: name)) }
        return dots
    }

    private var links: [NeckLink] {
        guard let twin = partner else { return [] }
        return [NeckLink(fromString: string, fromFret: fret, toString: twin.0, toFret: twin.1)]
    }

    var body: some View {
        let name = noteName(midiAt(string, fret))
        BodyText("If you've ever tuned by the 5th fret, you already know this. Play the 5th fret of the low E, then the open A string.")
        HStack(spacing: 8) {
            PlayButton("5th fret, low E") { player.note(midiAt(lowE, 5)) }
            PlayButton("Open A", highlighted: true) { player.note(midiAt(1, 0)) }
        }
        LessonPanel {
            NeckView(strings: [0, 1], frets: 12, dots: dots(name), leftHanded: leftHanded, links: links) { s, f in
                string = s
                fret = f
                player.note(midiAt(s, f))
            }
        }
        LessonPanel {
            if let twin = partner {
                SmallText("Tap any fret on either string to find its twin. \(name) on the \(stringName(string)) string, fret \(fret) = \(name) on the \(stringName(twin.0)) string, fret \(twin.1).")
            } else {
                SmallText("That's \(name), below the 5th fret. The A string can't reach it: it starts at A.")
            }
        }
        BodyText("The same note. So the A string is the E string carrying on, starting where its 5th fret is. Any fret on A is the same note as 5 frets further toward the body on E.")
        SmallText("Every pair of neighbouring strings works like this, with one exception, G to B. You'll meet it in two pages.")
    }
}

private struct CountOntoNextString: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var interval = FirstInterval.fifth
    @State private var stage = CountAcross.Stage.countAlong
    private let count = CountAcross.shared
    private let stages: [CountAcross.Stage] = [.countAlong, .cross, .whatsLeft]

    var body: some View {
        let root = Int(count.ROOT_FRET)
        let string = Int(count.landingString(interval: interval))
        let fret = Int(count.landingFret(interval: interval))
        let along = root + Int(interval.frets)
        let isOctave = interval == FirstInterval.octave
        BodyText("You've just seen that the A string starts where the E string's 5th fret is. So stepping up one string covers 5 frets for free.")
        BodyText("Pick an interval, then follow the count. The root is A, on the low E string's 5th fret.")
        Chips(options: learning.firstIntervals(), selected: interval, label: { $0 == FirstInterval.octave ? "Octave" : $0.label }) {
            interval = $0
            stage = .countAlong
        }
        Chips(options: stages, selected: stage, label: { "\(Int($0.ordinal) + 1). \($0.title)" }) {
            stage = $0
            if $0 == .whatsLeft { playRootThen(string, fret) }
        }
        LessonPanel {
            NeckView(strings: [0, 1, 2], frets: 17, dots: dots(root: root, along: along, string: string, fret: fret), leftHanded: leftHanded,
                     arcs: arcs(root: root, along: along),
                     links: links(root: root, string: string, fret: fret)) { s, f in
                player.note(midiAt(s, f))
            }
            BodyText(text())
        }
        HStack(spacing: 8) {
            PlayButton("Root, then the \(isOctave ? "octave" : interval.label)", highlighted: true) { playRootThen(string, fret) }
            if stage != .whatsLeft {
                OutlineButton("Next step") {
                    let next = stages[Int(stage.ordinal) + 1]
                    stage = next
                    if next == .whatsLeft { playRootThen(string, fret) }
                }
            }
        }
        SmallText("In short, from any root on the low E or A string:")
        LessonPanel {
            KeyLine("5", "Next string, 2 frets toward the body")
            KeyLine("3", "Next string, 1 fret back toward the nut")
            KeyLine("b3", "Next string, 2 frets back toward the nut")
            KeyLine("b7", "Two strings over, same fret")
            KeyLine("8", "Two strings over, 2 frets toward the body")
        }
    }

    private func playRootThen(_ string: Int, _ fret: Int) {
        player.sequence([midiAt(lowE, Int(count.ROOT_FRET)), midiAt(string, fret)], gap: 0.6)
    }

    private func text() -> String {
        switch stage {
        case .countAlong: return count.countAlong(interval: interval)
        case .cross: return count.cross(interval: interval)
        default: return count.whatsLeft(interval: interval)
        }
    }

    private func dots(root: Int, along: Int, string: Int, fret: Int) -> [NeckDot] {
        var dots = [labelledDot(lowE, root, "R")]
        if stage != .whatsLeft { dots.append(labelledDot(lowE, along, interval.label)) }
        if stage == .cross { dots.append(NeckDot(string: string, fret: root, label: "", colour: Stage.faint, ghost: true)) }
        if stage == .whatsLeft { dots.append(labelledDot(string, fret, interval.label)) }
        return dots
    }

    private func arcs(root: Int, along: Int) -> [NeckArc] {
        switch stage {
        case .countAlong: return [NeckArc(string: lowE, from: root, to: along, label: "\(interval.frets) frets")]
        case .cross:
            return (0..<Int(count.crossPieceCount(interval: interval))).map { i in
                let index = Int32(i)
                return NeckArc(string: lowE, from: Int(count.crossPieceFrom(interval: interval, index: index)),
                               to: Int(count.crossPieceTo(interval: interval, index: index)),
                               label: count.crossPieceLabel(interval: interval, index: index))
            }
        default: return []
        }
    }

    private func links(root: Int, string: Int, fret: Int) -> [NeckLink] {
        switch stage {
        case .countAlong: return []
        case .cross: return [NeckLink(fromString: lowE, fromFret: root, toString: string, toFret: root)]
        default: return [NeckLink(fromString: lowE, fromFret: root, toString: string, toFret: fret)]
        }
    }
}

private struct GToBException: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var picked = GToB.shared.examples.first!
    private let g = 3
    private let b = 4

    var body: some View {
        BodyText("Every pair of neighbouring strings is 5 frets apart, except G to B. B starts at the G string's 4th fret.")
        LessonPanel {
            NeckView(strings: [g, b], frets: 8, dots: [labelledDot(g, 4, "R", shown: "B"), labelledDot(b, 0, "R", shown: "B")], leftHanded: leftHanded,
                     links: [NeckLink(fromString: g, fromFret: 4, toString: b, toFret: 0)]) { s, f in
                player.note(midiAt(s, f))
            }
            SmallText("Tap the G string's 4th fret, then the open B. The same note.")
        }
        BodyText("So a move that crosses from G to B takes off 4, not 5. The note lands one fret further toward the body than the rule of thumb says.")
        SmallText("The same interval, a 5 above A, on either side of the exception:")
        Chips(options: GToB.shared.examples, selected: picked, label: { $0.name }) {
            picked = $0
            play([$0])
        }
        LessonPanel {
            NeckView(strings: [2, 3, 4], frets: 12,
                     dots: [labelledDot(Int(picked.rootString), Int(picked.rootFret), "R"), labelledDot(Int(picked.fiveString), Int(picked.fiveFret), "5")],
                     leftHanded: leftHanded,
                     links: [NeckLink(fromString: Int(picked.rootString), fromFret: Int(picked.rootFret), toString: Int(picked.fiveString), toFret: Int(picked.fiveFret))]) { s, f in
                player.note(midiAt(s, f))
            }
            BodyText(picked.text)
        }
        PlayButton("Play both", highlighted: true) { play(GToB.shared.examples) }
        SmallText("Both sound like a 5. B to the high E is a normal 5 frets again: only the G to B gap is different, and any move that passes over it picks up the extra fret.")
    }

    private func play(_ examples: [GToB.Example]) {
        player.sequence(examples.flatMap { [midiAt(Int($0.rootString), Int($0.rootFret)), midiAt(Int($0.fiveString), Int($0.fiveFret))] }, gap: 0.6)
    }
}

/// Building A major from the root, one interval move at a time: string, fret, label, and how you got there.
private let barreSteps: [(string: Int, fret: Int, label: String, text: String)] = [
    (0, 5, "R", "Start on the root: A, low E string, 5th fret."),
    (1, 7, "5", "The 5: next string, 2 frets toward the body."),
    (2, 7, "R", "The octave: two strings over from the root, 2 frets toward the body."),
    (3, 6, "3", "The 3: next string from that A, 1 fret back toward the nut."),
    (4, 5, "5", "Another 5, on the B string. The G to B quirk shifts it one fret toward the body."),
    (5, 5, "R", "And the root again on top. One finger across the 5th fret covers three of these."),
]

private struct StackThem: View {
    let player: LessonPlayer
    let leftHanded: Bool
    @State private var shown = 1

    var body: some View {
        let steps = Array(barreSteps.prefix(shown))
        let finished = shown == barreSteps.count
        BodyText("Start on a root. Add its 5 and its 3 using the moves you've just learned, and keep going up the strings.")
        LessonPanel {
            NeckView(strings: Array(0...5), frets: 9, dots: steps.map { labelledDot($0.string, $0.fret, $0.label) }, leftHanded: leftHanded) { s, f in
                player.note(midiAt(s, f))
            }
        }
        LessonPanel {
            ForEach(Array(steps.enumerated()), id: \.offset) { _, step in KeyLine(step.label, step.text) }
        }
        HStack(spacing: 8) {
            if finished {
                PlayButton("Start again") { shown = 1 }
            } else {
                PlayButton("Add the next note", highlighted: true) {
                    shown += 1
                    let step = barreSteps[shown - 1]
                    player.note(midiAt(step.string, step.fret))
                }
            }
            PlayButton("Hear it", highlighted: finished) { player.together(steps.map { midiAt($0.string, $0.fret) }) }
        }
        if finished {
            BodyText("That's the A major barre chord everyone learns as a shape. Now you know why each finger is where it is.")
        }
    }
}
