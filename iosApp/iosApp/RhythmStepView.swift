import SwiftUI
import PickAndPenCore

/// Step 4: strum or fingerpick, then a pattern. Each pattern is drawn the way a guitar teacher would
/// write it: arrows for strums, a mini tab for picking. Tap one to hear your verse played with it.
struct RhythmStepView: View {
    @EnvironmentObject private var model: AppModel
    @State private var playing: RhythmPattern?

    var body: some View {
        let song = model.song
        if let feel = song.feel, let key = song.key, let verse = song.progression {
            let current = model.loop == nil ? nil : playing
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 12) {
                    ForEach(Music.shared.playStyles(), id: \.self) { style in
                        StyleTile(style: style, selected: song.style == style, feel: feel) {
                            Haptics.pick()
                            model.sound.stop()
                            model.flow.chooseStyle(style: style)
                        }
                    }
                }

                if let style = song.style {
                    SectionLabel("\(style.title) patterns").padding(.top, 24).padding(.bottom, 10)
                    VStack(spacing: 12) {
                        ForEach(Music.shared.rhythmPatterns(style: style), id: \.self) { pattern in
                            let isPlaying = current == pattern
                            ChoiceCard(selected: song.rhythmId == pattern.id, accent: Stage.colours(for: feel), action: {
                                Haptics.pick()
                                model.flow.chooseRhythm(pattern: pattern)
                                playing = pattern
                                model.sound.loop(chords: Music.shared.chords(progression: verse, key: key), tempo: song.tempo, pattern: pattern)
                            }) {
                                HStack {
                                    VStack(alignment: .leading, spacing: 4) {
                                        Text(pattern.name).font(AppFont.title).foregroundStyle(Stage.text)
                                        if Music.shared.suits(pattern: pattern, feel: feel) {
                                            Text("Suits your feel")
                                                .font(AppFont.bodySmall).foregroundStyle(Stage.text)
                                                .padding(.horizontal, 10).padding(.vertical, 3)
                                                .background(Stage.faint, in: Capsule())
                                        }
                                    }
                                    Spacer()
                                    PlayStopButton(isPlaying: isPlaying) {
                                        if isPlaying {
                                            model.sound.stop()
                                        } else {
                                            model.flow.chooseRhythm(pattern: pattern)
                                            playing = pattern
                                            model.sound.loop(chords: Music.shared.chords(progression: verse, key: key), tempo: song.tempo, pattern: pattern)
                                        }
                                    }
                                }
                                PatternDiagram(pattern: pattern).padding(.vertical, 14)
                                Text(pattern.description_).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }
                    }
                }
            }
            .onDisappear { model.sound.stop() }
        }
    }
}

private struct StyleTile: View {
    let style: PlayStyle
    let selected: Bool
    let feel: Feel
    let action: () -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
        Button(action: action) {
            VStack(alignment: .leading, spacing: 2) {
                Image(systemName: style == PlayStyle.strum ? "arrow.up.arrow.down" : "hand.point.up")
                    .font(.system(size: 26, weight: .medium))
                Spacer(minLength: 0)
                Text(style.title).font(AppFont.title)
                Text(style.description_).font(AppFont.bodySmall).opacity(0.78).lineLimit(3)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .foregroundStyle(.white)
            .padding(16)
            .frame(maxWidth: .infinity, minHeight: 150, maxHeight: 150, alignment: .leading)
            .background {
                ZStack {
                    if selected {
                        shape.fill(Stage.gradient(for: feel))
                        shape.strokeBorder(.white, lineWidth: 3)
                    } else {
                        shape.fill(Stage.glass)
                        shape.strokeBorder(Stage.glassBorder)
                    }
                }
            }
            .shadow(color: selected ? Stage.colours(for: feel)[0].opacity(0.7) : .clear, radius: 14, y: 4)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

/// The pattern drawn across one bar, with the beat counted underneath ("1 & 2 & ..." or "1 · · 2 ...").
/// Strums are arrows. Picking is a mini tab: five lines for the five strings (bass at the bottom), a dot per note.
private struct PatternDiagram: View {
    let pattern: RhythmPattern

    var body: some View {
        let isStrum = pattern.style == PlayStyle.strum
        let slots = Int(pattern.slots)
        let marks = Music.shared.patternMarks(pattern: pattern)
        VStack(spacing: 4) {
            Canvas { context, size in
                let slotWidth = size.width / CGFloat(slots)
                func centre(_ slot: Int32) -> CGFloat { (CGFloat(slot) + 0.5) * slotWidth }

                // Faint marks on each beat.
                for beat in 0..<4 {
                    let x = CGFloat(beat) * size.width / 4
                    context.stroke(Path { $0.move(to: CGPoint(x: x, y: 0)); $0.addLine(to: CGPoint(x: x, y: size.height)) },
                                   with: .color(Stage.faint), lineWidth: 1)
                }

                if isStrum {
                    for mark in marks where mark.isStrum {
                        drawArrow(&context, x: centre(mark.slot), height: size.height, down: mark.down,
                                  colour: Stage.text.opacity(mark.down ? 1 : 0.75))
                    }
                } else {
                    let gap = size.height / 5
                    func stringY(_ s: Int) -> CGFloat { size.height - gap * (CGFloat(s) + 0.5) } // bass at the bottom
                    for s in 0..<5 {
                        context.stroke(Path { $0.move(to: CGPoint(x: 0, y: stringY(s))); $0.addLine(to: CGPoint(x: size.width, y: stringY(s))) },
                                       with: .color(Stage.glassBorder), lineWidth: 1)
                    }
                    for mark in marks where !mark.isStrum {
                        for string in mark.strings {
                            let r = gap * 0.38
                            let c = CGPoint(x: centre(mark.slot), y: stringY(string.intValue))
                            context.fill(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: r * 2, height: r * 2)), with: .color(Stage.text))
                        }
                    }
                }
            }
            .frame(height: isStrum ? 44 : 64)

            HStack(spacing: 0) {
                let labels = Music.shared.beatLabels(pattern: pattern)
                ForEach(Array(labels.enumerated()), id: \.offset) { slot, label in
                    let onBeat = slot % (slots / 4) == 0
                    Text(label)
                        .font(AppFont.bodySmall)
                        .foregroundStyle(onBeat ? Stage.text : Stage.subtleText)
                        .frame(maxWidth: .infinity)
                }
            }
        }
        .accessibilityElement()
        .accessibilityLabel("Pattern diagram")
    }

    /// A vertical arrow: pointing down for a down strum, up for an up strum.
    private func drawArrow(_ context: inout GraphicsContext, x: CGFloat, height: CGFloat, down: Bool, colour: Color) {
        let stroke = height * 0.09
        let y0 = stroke
        let y1 = height - stroke
        let tipY = down ? y1 : y0
        let dir: CGFloat = down ? -1 : 1
        let head = height * 0.28
        var path = Path()
        path.move(to: CGPoint(x: x, y: y0)); path.addLine(to: CGPoint(x: x, y: y1))
        path.move(to: CGPoint(x: x, y: tipY)); path.addLine(to: CGPoint(x: x - head * 0.7, y: tipY + dir * head))
        path.move(to: CGPoint(x: x, y: tipY)); path.addLine(to: CGPoint(x: x + head * 0.7, y: tipY + dir * head))
        context.stroke(path, with: .color(colour), style: StrokeStyle(lineWidth: stroke, lineCap: .round))
    }
}

struct RhythmStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { RhythmStepView().padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
