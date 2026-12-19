import SwiftUI
import SketchpadCore

/// Step 5: loop the whole song and show where the good notes are on the neck.
///
/// The scale is drawn as dots on a fretboard. The root is gold, and the notes of the chord that's
/// playing right now get a white ring, so you can see which notes will sound strongest at this moment.
/// Left-handed players get the neck mirrored, with the nut on the right, exactly as they see their guitar.
struct PlayStepView: View {
    @EnvironmentObject private var model: AppModel
    let openSettings: () -> Void

    @State private var choice: ScaleChoice = ScaleChoice.pentatonic
    @State private var started = false

    var body: some View {
        let song = model.song
        let chords = Music.shared.songChords(song: song)
        if let key = song.key, !chords.isEmpty {
            let isPlaying = started && model.loop != nil
            let bar = isPlaying ? min(model.playingBar ?? 0, chords.count - 1) : 0
            let chord = chords[bar]
            let upcoming = chords[(bar + 1) % chords.count]
            // In the last beat of a bar, the next chord's notes show too, so you can aim for them.
            let next: Chord? = isPlaying && model.inLastBeat ? upcoming : nil
            let leftHanded = model.settings.handedness == Handedness.left

            VStack(alignment: .leading, spacing: 14) {
                nowPlaying(song: song, chords: chords, bar: bar, isPlaying: isPlaying)

                // A native segmented control for the three scales.
                Picker("Scale", selection: $choice) {
                    ForEach(Music.shared.scaleChoices(), id: \.self) { option in
                        Text(option.title).tag(option)
                    }
                }
                .pickerStyle(.segmented)
                Text(choice.description_).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                    .fixedSize(horizontal: false, vertical: true)

                GlassPanel {
                    HStack {
                        SectionLabel(Music.shared.scaleTitle(key: key, choice: choice))
                        Spacer()
                        Button("\(model.settings.handedness.label) ›", action: openSettings)
                            .font(AppFont.labelMedium)
                            .foregroundStyle(Stage.subtleText)
                    }
                    FretboardView(key: key, choice: choice, chord: chord, next: next, leftHanded: leftHanded) { midi in
                        model.sound.playNote(midi: midi)
                    }
                    .padding(.vertical, 10)
                    legend(key: key, chord: chord, next: upcoming, isPlaying: isPlaying)
                }

                GlassPanel {
                    SectionLabel("How to start").padding(.bottom, 8)
                    ForEach([
                        "Pick two or three notes next to each other and just play with the rhythm. Timing matters more than notes.",
                        "Start a phrase anywhere, but try ending it on a gold root. It sounds like coming home.",
                        Music.shared.changeTip,
                    ], id: \.self) { tip in
                        Text("•  \(tip)").font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.vertical, 3)
                    }
                }
            }
            .onDisappear {
                started = false
                model.sound.stop()
            }
        }
    }

    /// Which chord is sounding, where we are in the song, and the play/stop button.
    private func nowPlaying(song: SongDraft, chords: [Chord], bar: Int, isPlaying: Bool) -> some View {
        let position = Music.shared.position(song: song, bar: Int32(bar))
        let next = chords[(bar + 1) % chords.count]
        return GlassPanel {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    SectionLabel(isPlaying ? "Now playing" : "Ready when you are")
                    Text(chords[bar].symbol).font(AppFont.display).foregroundStyle(Stage.text)
                    Text(isPlaying
                         ? "\(position.sectionLabel) · bar \(position.barInSection) of \(position.sectionBars) · next \(next.symbol)"
                         : "Press play to loop your whole song with your \(Music.shared.rhythm(song: song).name.lowercased()) rhythm.")
                        .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 0)
                PlayStopButton(isPlaying: isPlaying, size: 56) {
                    if isPlaying {
                        started = false
                        model.sound.stop()
                    } else {
                        started = true
                        model.sound.loop(chords: chords, tempo: song.tempo, pattern: Music.shared.rhythm(song: song))
                    }
                }
            }
            // The notes of this chord and the next, so you get used to what each chord is made of.
            let now = chords[bar]
            let shared = Music.shared.sharedNotes(chord: now, other: next)
            let tonic = song.key?.tonic.name
            Rectangle().fill(Stage.glassBorder).frame(height: 1).padding(.vertical, 12)
            chordNotes(Music.shared.nowNotesLabel(now: now), Music.shared.chordNoteNames(chord: now), shared, tonic)
            HStack(spacing: 10) {
                chordNotes(Music.shared.nextNotesLabel(next: next), Music.shared.chordNoteNames(chord: next), shared, tonic)
                if let both = Music.shared.sharedText(now: now, next: next) {
                    Text(both).font(AppFont.labelMedium).foregroundStyle(Stage.subtleText)
                }
            }
            .padding(.top, 8)
        }
    }

    /// "Notes in G" then a dot per note: the key's root gold, a note shared with the other chord ringed teal.
    private func chordNotes(_ label: String, _ names: [String], _ shared: Set<String>, _ tonic: String?) -> some View {
        HStack(spacing: 6) {
            Text(label).font(AppFont.labelMedium).foregroundStyle(Stage.subtleText).frame(width: 96, alignment: .leading)
            ForEach(names, id: \.self) { name in
                let root = name == tonic
                Text(name).font(AppFont.labelMedium)
                    .foregroundStyle(root ? Stage.onTonic : Stage.onInKey)
                    .frame(width: 30, height: 30)
                    .background(root ? Stage.tonic : Stage.inKey, in: Circle())
                    .overlay(Circle().strokeBorder(shared.contains(name) ? Stage.third : .clear, lineWidth: 2.5))
            }
        }
    }

    private func legend(key: Key, chord: Chord, next: Chord, isPlaying: Bool) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                Circle().fill(Stage.tonic).frame(width: 12, height: 12)
                Text("Root (\(key.tonic.name))")
                Circle().fill(Stage.inKey).frame(width: 12, height: 12)
                    .overlay(Circle().stroke(.white, lineWidth: 1.5).padding(-2))
                    .padding(.leading, 6)
                Text(isPlaying ? "In \(chord.symbol), playing now" : "In \(chord.symbol), the first chord")
            }
            if isPlaying && Music.shared.sharedText(now: chord, next: next) != nil {
                HStack(spacing: 8) {
                    Circle().fill(Stage.inKey).frame(width: 12, height: 12)
                        .overlay(Circle().stroke(Stage.third, lineWidth: 2).padding(-2))
                    Text(Music.shared.bothLegend)
                }
            }
        }
        .font(AppFont.labelMedium)
        .foregroundStyle(Stage.subtleText)
    }
}

/// The neck, drawn on a Canvas inside a sideways ScrollView. Every position is worked out as if
/// right-handed, then flipped for left-handers with `x = width - x`. One flip, in one place.
private struct FretboardView: View {
    let key: Key
    let choice: ScaleChoice
    let chord: Chord
    let next: Chord?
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
        let spots = Music.shared.fretSpots(key: key, choice: choice, chord: chord, next: next)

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
                        draw(&context, size: size, frets: frets, strings: strings, spots: spots)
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
        .accessibilityLabel(Music.shared.scaleTitle(key: key, choice: choice))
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

    private func draw(_ context: inout GraphicsContext, size: CGSize, frets: Int, strings: Int, spots: [FretSpot]) {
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
            context.fill(dot(centre, dotRadius), with: .color(spot.isRoot ? Stage.tonic : Stage.inKey))
            if spot.inChord {
                context.stroke(dot(centre, dotRadius + 3), with: .color(.white), lineWidth: 2)
            } else if spot.inBoth {
                context.stroke(dot(centre, dotRadius + 3), with: .color(Stage.third), lineWidth: 2.8)
            }
            context.draw(Text(spot.name).font(.system(size: 11, weight: .bold))
                            .foregroundColor(spot.isRoot ? Stage.onTonic : Stage.onInKey),
                         at: centre)
        }
    }
}

struct PlayStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { PlayStepView(openSettings: {}).padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
