import SwiftUI
import PickAndPenCore

/// Step 3: pick chorus chords (suggested to contrast with your verse), then lay the song out.
struct StructureStepView: View {
    @EnvironmentObject private var model: AppModel

    /// What's looping right now: one chorus suggestion, or the whole song.
    private enum Playing: Equatable {
        case chorus(Progression)
        case wholeSong
    }
    @State private var playing: Playing?

    var body: some View {
        let song = model.song
        if let feel = song.feel, let key = song.key {
            let current = model.loop == nil ? nil : playing
            VStack(alignment: .leading, spacing: 0) {
                // --- Chorus
                SectionLabel("Chorus chords").padding(.bottom, 10)
                if let intro = Music.shared.chorusIntro(song: song) {
                    Text(intro)
                        .font(AppFont.bodyMedium)
                        .foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.bottom, 12)
                }
                VStack(spacing: 12) {
                    ForEach(Music.shared.chorusSuggestions(song: song), id: \.self) { suggestion in
                        let isPlaying = current == .chorus(suggestion)
                        ProgressionCard(
                            progression: suggestion,
                            key: key,
                            selected: song.chorus == suggestion,
                            accent: Stage.colours(for: feel),
                            playingBar: isPlaying ? model.playingBar : nil,
                            isPlaying: isPlaying,
                            onPick: {
                                Haptics.pick()
                                model.flow.chooseChorus(chorus: suggestion)
                                playing = .chorus(suggestion)
                                model.sound.loop(
                                    chords: Music.shared.chords(progression: suggestion, key: key),
                                    tempo: model.sound.pace.previewTempo(tempo: song.tempo),
                                    pattern: Music.shared.rhythm(song: song)
                                )
                            },
                            onStop: { model.sound.stop() }
                        )
                    }
                }

                // --- Layout
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        SectionLabel("Song layout")
                        Text("\(Music.shared.totalBars(song: song)) bars · \(Music.shared.lengthText(song: song))")
                            .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                    }
                    Spacer()
                    PlayStopButton(isPlaying: current == .wholeSong) {
                        if current == .wholeSong {
                            model.sound.stop()
                        } else if !song.layout.isEmpty {
                            playing = .wholeSong
                            model.sound.loop(chords: Music.shared.songChords(song: song), tempo: song.tempo, pattern: Music.shared.rhythm(song: song))
                        }
                    }
                }
                .padding(.top, 28)
                Text("Reorder with the arrows, or hold the handle on the left and drag.")
                    .font(AppFont.bodySmall).foregroundStyle(Stage.subtleText)
                    .padding(.top, 4)
                    .padding(.bottom, 10)

                SectionList(
                    song: song,
                    playingSection: current == .wholeSong ? model.playingBar.map { Int(Music.shared.position(song: song, bar: Int32($0)).sectionIndex) } : nil
                )

                AddSectionButtons().padding(.top, 14)
            }
            .onDisappear { model.sound.stop() }
        }
    }
}

/// The song's sections as a list you can rearrange: tap the arrows, or drag the handle.
///
/// How the drag works: while you hold the handle we move its row with your finger (an offset).
/// Every row is the same height, so the distance dragged divided by the row height tells us how many
/// places it moved. When you let go we tell the view model, and the list redraws in the new order.
private struct SectionList: View {
    @EnvironmentObject private var model: AppModel
    let song: SongDraft
    let playingSection: Int?

    private let rowHeight: CGFloat = 64
    private let gap: CGFloat = 8
    @State private var dragging: Int?
    @State private var dragOffset: CGFloat = 0

    var body: some View {
        let layout = song.layout
        VStack(spacing: gap) {
            ForEach(Array(layout.enumerated()), id: \.element.id) { index, section in
                let isDragged = dragging == index
                SectionRow(
                    title: section.type.label,
                    chords: Music.shared.sectionChords(song: song, section: section),
                    lit: playingSection == index,
                    lifted: isDragged,
                    canMoveUp: index > 0,
                    canMoveDown: index < layout.count - 1,
                    onMoveUp: { move(index, index - 1) },
                    onMoveDown: { move(index, index + 1) },
                    onRemove: { model.flow.removeSection(id: section.id) },
                    handleGesture: dragGesture(index: index, count: layout.count)
                )
                .frame(height: rowHeight)
                .offset(y: isDragged ? dragOffset : 0)
                .zIndex(isDragged ? 1 : 0)
            }
        }
        .animation(.spring(response: 0.3, dampingFraction: 0.85), value: layout.map(\.id))
    }

    private func move(_ from: Int, _ to: Int) {
        Haptics.pick()
        model.flow.moveSection(from: Int32(from), to: Int32(to))
    }

    private func dragGesture(index: Int, count: Int) -> some Gesture {
        DragGesture(minimumDistance: 2)
            .onChanged { value in
                if dragging == nil { Haptics.pick() }
                dragging = index
                dragOffset = value.translation.height
            }
            .onEnded { value in
                let places = Int((value.translation.height / (rowHeight + gap)).rounded())
                let to = min(max(index + places, 0), count - 1)
                dragging = nil
                dragOffset = 0
                if to != index { move(index, to) }
            }
    }
}

private struct SectionRow<G: Gesture>: View {
    let title: String
    let chords: String
    let lit: Bool
    let lifted: Bool
    let canMoveUp: Bool
    let canMoveDown: Bool
    let onMoveUp: () -> Void
    let onMoveDown: () -> Void
    let onRemove: () -> Void
    let handleGesture: G

    var body: some View {
        let text = lit ? Stage.onAccent : Stage.text
        let shape = RoundedRectangle(cornerRadius: 18, style: .continuous)
        HStack(spacing: 0) {
            // A generous touch area around the handle, so it's easy to grab.
            Image(systemName: "line.3.horizontal")
                .foregroundStyle(text.opacity(0.6))
                .frame(width: 44)
                .frame(maxHeight: .infinity)
                .contentShape(Rectangle())
                .gesture(handleGesture)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(AppFont.titleMedium).foregroundStyle(text)
                Text(chords).font(AppFont.bodySmall).foregroundStyle(text.opacity(0.7)).lineLimit(1)
            }
            Spacer(minLength: 4)
            rowButton("chevron.up", enabled: canMoveUp, colour: text, label: "Move up", action: onMoveUp)
            rowButton("chevron.down", enabled: canMoveDown, colour: text, label: "Move down", action: onMoveDown)
            rowButton("xmark", enabled: true, colour: text.opacity(0.7), label: "Remove", action: onRemove)
        }
        .padding(.trailing, 6)
        .background(lit ? Stage.accent : (lifted ? Stage.glassBorder : Stage.glass), in: shape)
        .overlay(shape.strokeBorder(lifted ? Stage.accent : Stage.glassBorder))
        .scaleEffect(lifted ? 1.02 : 1)
    }

    private func rowButton(_ symbol: String, enabled: Bool, colour: Color, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(colour.opacity(enabled ? 0.9 : 0.25))
                .frame(width: 36, height: 36)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }
}

/// "+ Intro", "+ Verse"... One button per kind of section, wrapping onto a second line if needed.
private struct AddSectionButtons: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 96), spacing: 8)], alignment: .leading, spacing: 8) {
            ForEach(Music.shared.sectionTypes(), id: \.self) { type in
                Button {
                    Haptics.pick()
                    model.flow.addSection(type: type)
                } label: {
                    Text("+ \(type.label)")
                        .font(AppFont.titleMedium)
                        .foregroundStyle(Stage.text)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                        .overlay(Capsule().strokeBorder(Stage.glassBorder))
                }
                .buttonStyle(.plain)
            }
        }
    }
}

struct StructureStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { StructureStepView().padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
