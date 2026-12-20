import SwiftUI
import UIKit
import PickAndPenCore

// What Your loop and Play the song share: the chord strip, the three ideas and the neck for each.
// The same screens as LoopStep.kt and Neck.kt in the Compose app.

/// One cell per bar, each chord's notes under its name, so you learn what each chord is made of.
/// While it plays, the next chord's notes that it shares with the one playing now turn teal.
/// Long loops wrap onto more rows of four.
struct ChordStrip: View {
    let chords: [Chord]
    /// The bar sounding now, or nil when nothing plays.
    let current: Int?

    var body: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 6), count: 4), spacing: 6) {
            ForEach(Array(chords.enumerated()), id: \.offset) { i, chord in
                let lit = i == current
                let shared: Set<String> = {
                    guard let current, i == current + 1 else { return [] }
                    return ComposeHelp.shared.sharedNotes(chord: chord, other: chords[current])
                }()
                VStack(spacing: 2) {
                    Text(chord.shortSymbol).font(AppFont.title).foregroundStyle(lit ? Stage.onAccent : Stage.text.opacity(0.85))
                    notes(chord, shared: shared, lit: lit)
                }
                .frame(maxWidth: .infinity, minHeight: 64)
                .background(lit ? Stage.accent : Stage.faint, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                .animation(.easeOut(duration: 0.12), value: lit)
            }
        }
    }

    private func notes(_ chord: Chord, shared: Set<String>, lit: Bool) -> Text {
        let names = ComposeHelp.shared.noteNames(chord: chord)
        var text = Text("")
        for (n, name) in names.enumerated() {
            if n > 0 { text = text + Text(" ") }
            text = text + (shared.contains(name) ? Text(name).foregroundColor(Stage.third).bold() : Text(name))
        }
        return text.font(AppFont.labelSmall).foregroundColor(lit ? Stage.onAccent.opacity(0.75) : Stage.subtleText)
    }
}

/// Land on the chord, Aim for the next, Fill the gap: all open, in the order they're suggested.
struct PracticeTabs: View {
    let selected: PracticeIdea
    let onSelect: (PracticeIdea) -> Void

    var body: some View {
        HStack(spacing: 4) {
            ForEach(ComposeHelp.shared.practiceIdeas(), id: \.self) { idea in
                let on = idea == selected
                Button {
                    Haptics.pick()
                    onSelect(idea)
                } label: {
                    Text(idea.label)
                        .font(AppFont.labelMedium)
                        .multilineTextAlignment(.center)
                        .foregroundStyle(on ? Stage.onAccent : Stage.text)
                        .frame(maxWidth: .infinity, minHeight: 44)
                        .padding(.horizontal, 4)
                        .background(on ? Stage.accent : Color.clear, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(on ? [.isSelected] : [])
            }
        }
        .padding(4)
        .background(Stage.glass, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
    }
}

/// Four cells, the one sounding now lit and [emphasise] tinted teal, with a note such as "F next".
struct BeatStrip: View {
    let labels: [String]
    let lit: Int?
    var emphasise: Int? = nil
    var trailing: String? = nil

    var body: some View {
        HStack(spacing: 6) {
            ForEach(Array(labels.enumerated()), id: \.offset) { i, label in
                Text(label)
                    .font(AppFont.labelMedium)
                    .foregroundStyle(i == lit ? Stage.onAccent : Stage.text.opacity(0.85))
                    .frame(maxWidth: .infinity, minHeight: 30)
                    .background(i == lit ? Stage.accent : (i == emphasise ? Stage.third.opacity(0.5) : Stage.faint),
                                in: RoundedRectangle(cornerRadius: 8, style: .continuous))
            }
            if let trailing {
                Text(trailing).font(AppFont.labelMedium).foregroundStyle(Stage.third).padding(.leading, 4)
            }
        }
    }
}

/// The beats (or bars) under the chord strip for Aim and Fill. Nothing for Land.
struct PracticeBeats: View {
    let idea: PracticeIdea
    let chords: [Chord]
    let bar: Int
    let beat: Int?
    let aimWindow: AimWindow
    let fillMode: FillMode

    var body: some View {
        let labels = ComposeHelp.shared.beatLabels(idea: idea, mode: fillMode)
        let lit = beat.map { Int(ComposeHelp.shared.beatLit(idea: idea, mode: fillMode, bar: Int32(bar), beat: Int32($0))) }
        switch idea {
        case PracticeIdea.aim:
            BeatStrip(labels: labels, lit: lit, emphasise: aimWindow == AimWindow.lastBeat ? 3 : nil,
                      trailing: "\(chords[(bar + 1) % chords.count].shortSymbol) next")
        case PracticeIdea.fill:
            BeatStrip(labels: labels, lit: lit, emphasise: 3)
        default:
            EmptyView()
        }
    }
}

/// What to play for the idea that's picked: a few words, then the neck with the right notes marked,
/// and the choices that go with it (when to show the next chord, where the fill goes).
struct PracticeNeck: View {
    @EnvironmentObject private var model: AppModel
    let idea: PracticeIdea
    let key: Key
    let chords: [Chord]
    let bar: Int
    let aimingAt: Chord?
    let isPlaying: Bool
    let openSettings: () -> Void

    @State private var choice: ScaleChoice = ScaleChoice.pentatonic

    var body: some View {
        let settings = model.settings
        let chord = chords[bar]
        let upcoming = chords[(bar + 1) % chords.count]
        let aiming = idea == PracticeIdea.aim
        let filling = idea == PracticeIdea.fill
        let fillInto = ComposeHelp.shared.fillInto(chords: chords, bar: Int32(bar), mode: settings.fillMode)
        let spots = ComposeHelp.shared.practiceSpots(key: key, choice: choice, chord: chord,
                                                     next: aiming ? aimingAt : nil, aiming: aiming,
                                                     fillInto: filling ? fillInto : nil)

        VStack(alignment: .leading, spacing: 14) {
            Text(ComposeHelp.shared.practiceText(idea: idea, window: settings.aimWindow, mode: settings.fillMode))
                .font(AppFont.bodyMedium).foregroundStyle(Stage.text.opacity(0.85))
                .fixedSize(horizontal: false, vertical: true)

            GlassPanel {
                HStack {
                    SectionLabel(Music.shared.scaleTitle(key: key, choice: choice))
                    Spacer()
                    Button("\(settings.handedness.label) ›", action: openSettings)
                        .font(AppFont.labelMedium)
                        .foregroundStyle(Stage.subtleText)
                }
                FretboardView(key: key, spots: spots, leftHanded: settings.handedness == Handedness.left) { midi in
                    model.sound.playNote(midi: midi)
                }
                .padding(.vertical, 10)
                legend(chord: chord, upcoming: upcoming, aiming: aiming, filling: filling, fillInto: fillInto)
                Picker("Scale", selection: $choice) {
                    ForEach(Music.shared.scaleChoices(), id: \.self) { option in
                        Text(option.title).tag(option)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.top, 12)
            }

            if filling {
                choiceRow(title: "Fill on") {
                    ForEach(ComposeHelp.shared.fillModes(), id: \.self) { mode in
                        Chip(title: mode.label, selected: mode == settings.fillMode) { model.settingsModel.setFillMode(mode: mode) }
                    }
                }
            }
            if aiming {
                choiceRow(title: "Show the next chord for") {
                    ForEach(ComposeHelp.shared.aimWindows(), id: \.self) { window in
                        Chip(title: window.label, selected: window == settings.aimWindow) { model.settingsModel.setAimWindow(window: window) }
                    }
                }
            }
        }
    }

    private func choiceRow<Content: View>(title: String, @ViewBuilder content: () -> Content) -> some View {
        HStack(spacing: 6) {
            Text(title).font(AppFont.bodyMedium).foregroundStyle(Stage.text)
            Spacer(minLength: 4)
            content()
        }
    }

    @ViewBuilder
    private func legend(chord: Chord, upcoming: Chord, aiming: Bool, filling: Bool, fillInto: Chord) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            if filling {
                HStack(spacing: 14) {
                    LegendItem(colour: Stage.tonic, ring: nil, text: "Root (\(key.tonic.name))")
                    HStack(spacing: 6) {
                        Text("1").font(.system(size: 10, weight: .bold)).foregroundStyle(Stage.onAccent)
                            .frame(width: 16, height: 16).background(Stage.accent, in: Circle())
                        Text("A fill to try, in order, into \(fillInto.shortSymbol)")
                    }
                }
            } else if aiming && upcoming.symbol != chord.symbol {
                LegendItem(colour: Stage.inKey, ring: Stage.third, text: "In \(chord.shortSymbol) and \(upcoming.shortSymbol)")
                HStack(spacing: 14) {
                    LegendItem(colour: Stage.inKey, ring: .white, text: "\(chord.shortSymbol) only")
                    LegendItem(colour: Stage.inKey, ring: .white, dashed: true, text: "\(upcoming.shortSymbol) only")
                }
            } else {
                HStack(spacing: 14) {
                    LegendItem(colour: Stage.tonic, ring: nil, text: "Root (\(key.tonic.name))")
                    LegendItem(colour: Stage.inKey, ring: .white,
                               text: isPlaying ? "In \(chord.shortSymbol), playing now" : "In \(chord.shortSymbol), the first chord")
                }
                LegendItem(colour: Stage.inKey, ring: nil, text: "Rest of the scale")
            }
        }
        .font(AppFont.labelMedium)
        .foregroundStyle(Stage.subtleText)
    }
}

/// A dot and its label, kept together so they never wrap apart.
struct LegendItem: View {
    let colour: Color
    let ring: Color?
    var dashed = false
    let text: String

    var body: some View {
        HStack(spacing: 6) {
            Circle().fill(colour).frame(width: 12, height: 12)
                .overlay {
                    if let ring {
                        Circle().stroke(ring, style: StrokeStyle(lineWidth: 1.5, dash: dashed ? [3, 2] : [])).padding(-2)
                    }
                }
            Text(text)
        }
        .fixedSize()
    }
}

/// A small pill you pick, white when it's on.
struct Chip: View {
    let title: String
    let selected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(AppFont.labelMedium)
                .foregroundStyle(selected ? Stage.onAccent : Stage.text)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(selected ? Stage.accent : Color.clear, in: Capsule())
                .overlay(Capsule().strokeBorder(selected ? Stage.accent : Stage.glassBorder))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? [.isSelected] : [])
    }
}

/// The neck, drawn on a Canvas inside a sideways ScrollView. Every position is worked out as if
/// right-handed, then flipped for left-handers with `x = width - x`. One flip, in one place.
struct FretboardView: View {
    let key: Key
    let spots: [FretSpot]
    let leftHanded: Bool
    let onTap: (Int32) -> Void

    // Measurements. The open-string column is narrower than a fret.
    private let openWidth: CGFloat = 34
    private let fretWidth: CGFloat = 50
    private let stringGap: CGFloat = 28
    private let topPad: CGFloat = 16
    private let bottomPad: CGFloat = 34
    private let dotRadius: CGFloat = 12

    var body: some View {
        let frets = Int(Music.shared.frets)
        let strings = Int(Music.shared.strings)
        let width = openWidth + fretWidth * CGFloat(frets)
        let height = topPad + stringGap * CGFloat(strings - 1) + bottomPad

        ScrollViewReader { scroller in
            ScrollView(.horizontal, showsIndicators: false) {
                ZStack(alignment: .topLeading) {
                    // Invisible markers, one per fret, so we can scroll to a fret by name.
                    HStack(spacing: 0) {
                        ForEach(columns(frets: frets), id: \.self) { fret in
                            Color.clear
                                .frame(width: fret == 0 ? openWidth : fretWidth, height: 1)
                                .id(fret)
                        }
                    }
                    Canvas { context, size in
                        draw(&context, size: size, frets: frets, strings: strings)
                    }
                    .frame(width: width, height: height)
                    .gesture(SpatialTapGesture().onEnded { tap in
                        onTap(midi(at: tap.location, width: width, frets: frets, strings: strings))
                    })
                }
            }
            // Start scrolled so the root on the low E string (where most scale shapes begin) has room before it.
            .onAppear { scrollToRoot(scroller) }
            .onChange(of: key) { _ in scrollToRoot(scroller) }
            .onChange(of: leftHanded) { _ in scrollToRoot(scroller) }
        }
        .accessibilityLabel("The neck")
        .accessibilityHint("Tap a note to hear it")
    }

    /// Fret columns in the order they appear on screen: nut first, or last for left-handers.
    private func columns(frets: Int) -> [Int] {
        leftHanded ? Array((0...frets).reversed()) : Array(0...frets)
    }

    private func scrollToRoot(_ scroller: ScrollViewProxy) {
        let start = max(Int(Music.shared.rootFretOnLowE(key: key)) - 2, 0)
        DispatchQueue.main.async {
            scroller.scrollTo(start, anchor: leftHanded ? .trailing : .leading)
        }
    }

    private func midi(at point: CGPoint, width: CGFloat, frets: Int, strings: Int) -> Int32 {
        let x = leftHanded ? width - point.x : point.x
        let string = min(max(Int(((point.y - topPad) / stringGap).rounded()), 0), strings - 1)
        let fret = x < openWidth ? 0 : min(Int((x - openWidth) / fretWidth) + 1, frets)
        return Music.shared.midiAt(string: Int32(string), fret: Int32(fret))
    }

    private func draw(_ context: inout GraphicsContext, size: CGSize, frets: Int, strings: Int) {
        func flip(_ x: CGFloat) -> CGFloat { leftHanded ? size.width - x : x }
        func xForFret(_ fret: Int) -> CGFloat { fret == 0 ? openWidth / 2 : openWidth + (CGFloat(fret) - 0.5) * fretWidth }
        func yForString(_ string: Int) -> CGFloat { topPad + CGFloat(string) * stringGap }
        func dot(_ centre: CGPoint, _ r: CGFloat) -> Path { Path(ellipseIn: CGRect(x: centre.x - r, y: centre.y - r, width: r * 2, height: r * 2)) }
        func line(_ a: CGPoint, _ b: CGPoint) -> Path { Path { $0.move(to: a); $0.addLine(to: b) } }
        let bottom = yForString(strings - 1)

        // Inlay dots, between the middle strings.
        for fret in 1...frets where Music.shared.hasInlay(fret: Int32(fret)) {
            let x = flip(xForFret(fret))
            if fret == 12 {
                context.fill(dot(CGPoint(x: x, y: (yForString(1) + yForString(2)) / 2), 5), with: .color(Stage.faint))
                context.fill(dot(CGPoint(x: x, y: (yForString(3) + yForString(4)) / 2), 5), with: .color(Stage.faint))
            } else {
                context.fill(dot(CGPoint(x: x, y: (yForString(2) + yForString(3)) / 2), 5), with: .color(Stage.faint))
            }
        }
        // Nut (thick) and frets.
        for fret in 0...frets {
            let x = flip(openWidth + CGFloat(fret) * fretWidth)
            context.stroke(line(CGPoint(x: x, y: yForString(0)), CGPoint(x: x, y: bottom)),
                           with: .color(fret == 0 ? Stage.text : Stage.glassBorder), lineWidth: fret == 0 ? 4 : 1.5)
        }
        // Strings: thicker as they get lower.
        for string in 0..<strings {
            let y = yForString(string)
            context.stroke(line(CGPoint(x: 0, y: y), CGPoint(x: size.width, y: y)),
                           with: .color(Stage.subtleText), lineWidth: 0.8 + CGFloat(string) * 0.35)
        }
        // Fret numbers along the bottom.
        for fret in 1...frets {
            context.draw(Text("\(fret)").font(.system(size: 11)).foregroundColor(Stage.subtleText),
                         at: CGPoint(x: flip(xForFret(fret)), y: bottom + 20))
        }
        // The notes.
        for spot in spots {
            let centre = CGPoint(x: flip(xForFret(Int(spot.fret))), y: yForString(Int(spot.string)))
            if let number = spot.number {
                // A fill to try: big white dots numbered in the order to play them.
                context.fill(dot(centre, dotRadius + 2), with: .color(Stage.accent))
                context.draw(Text("\(number.intValue)").font(.system(size: 13, weight: .bold)).foregroundColor(Stage.onAccent), at: centre)
                continue
            }
            if spot.outside {
                context.fill(dot(centre, dotRadius), with: .color(Stage.backdropBottom))
                context.stroke(dot(centre, dotRadius), with: .color(Stage.subtleText), lineWidth: 1)
            } else {
                context.fill(dot(centre, dotRadius), with: .color(spot.isRoot ? Stage.tonic : Stage.inKey))
            }
            if spot.inChord {
                context.stroke(dot(centre, dotRadius + 3), with: .color(.white), lineWidth: 2)
            } else if spot.inBoth {
                context.stroke(dot(centre, dotRadius + 3), with: .color(Stage.third), lineWidth: 2.8)
            } else if spot.inNext {
                context.stroke(dot(centre, dotRadius + 3), with: .color(.white), style: StrokeStyle(lineWidth: 2, dash: [4, 3]))
            }
            context.draw(Text(spot.name).font(.system(size: 11, weight: .bold))
                            .foregroundColor(spot.outside ? Stage.text : (spot.isRoot ? Stage.onTonic : Stage.onInKey)),
                         at: centre)
        }
    }
}

/// Keeps the screen on while [on] is true (music playing), and lets it sleep again when it stops
/// or when you leave the screen.
struct KeepScreenOn: ViewModifier {
    let on: Bool

    func body(content: Content) -> some View {
        content
            .onAppear { UIApplication.shared.isIdleTimerDisabled = on }
            .onChange(of: on) { UIApplication.shared.isIdleTimerDisabled = $0 }
            .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
    }
}

extension View {
    func keepScreenOn(_ on: Bool) -> some View { modifier(KeepScreenOn(on: on)) }
}
