import SwiftUI
import PickAndPenCore

/// Step 1: four feel tiles, then the key and tempo you're starting from.
struct FeelStepView: View {
    @EnvironmentObject private var model: AppModel
    @State private var confirmingStartOver = false

    var body: some View {
        let song = model.song
        VStack(alignment: .leading, spacing: 0) {
            LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
                ForEach(Music.shared.feels(), id: \.self) { feel in
                    FeelTile(feel: feel, selected: song.feel == feel) {
                        Haptics.pick()
                        model.flow.chooseFeel(feel: feel)
                        model.sound.play(chord: Music.shared.homeChord(key: feel.key))
                    }
                }
            }

            if let feel = song.feel, let key = song.key {
                Text(feel.description_)
                    .font(AppFont.body)
                    .foregroundStyle(Stage.text)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.vertical, 16)

                GlassPanel {
                    SectionLabel("Your starting point")
                    HStack {
                        Text("Key").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                        Spacer()
                        keyMenu(key)
                    }
                    .padding(.top, 14)
                    HStack {
                        Text("Tempo").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                        Spacer()
                        Text("\(song.tempo) BPM").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                            .monospacedDigit()
                        // A native stepper: tap to nudge, hold to keep going.
                        Stepper("Tempo", value: tempoBinding, in: Int(Music.shared.minTempo)...Int(Music.shared.maxTempo))
                            .labelsHidden()
                    }
                    .padding(.top, 14)
                }

                Button("Start a new song") { confirmingStartOver = true }
                    .font(AppFont.titleMedium)
                    .foregroundStyle(Stage.subtleText)
                    .padding(.vertical, 18)
                    .startOverAlert(isPresented: $confirmingStartOver) { model.sound.stop(); model.flow.startOver() }
            }
        }
    }

    /// The 12 keys with the same major or minor as yours, listed round the circle of fifths.
    private func keyMenu(_ key: Key) -> some View {
        Menu {
            ForEach(Music.shared.keyChoices(key: key), id: \.self) { option in
                Button(option.name) {
                    model.flow.changeKey(key: option)
                    model.sound.play(chord: Music.shared.homeChord(key: option))
                }
            }
        } label: {
            HStack(spacing: 6) {
                Text(key.name)
                Image(systemName: "chevron.up.chevron.down").font(.system(size: 11, weight: .semibold))
            }
            .font(AppFont.titleMedium)
            .foregroundStyle(Stage.text)
            .padding(.horizontal, 16)
            .padding(.vertical, 9)
            .overlay(Capsule().strokeBorder(Stage.glassBorder))
        }
    }

    /// A two-way connection for the Stepper: it reads the song's tempo, and writes through the view model.
    private var tempoBinding: Binding<Int> {
        Binding(
            get: { Int(model.song.tempo) },
            set: { model.flow.changeTempo(tempo: Int32($0)) }
        )
    }
}

private struct FeelTile: View {
    let feel: Feel
    let selected: Bool
    let action: () -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
        Button(action: action) {
            VStack(alignment: .leading, spacing: 2) {
                Image(systemName: Stage.symbol(for: feel)).font(.system(size: 26, weight: .medium))
                Spacer(minLength: 0)
                Text(feel.title).font(AppFont.title)
                Text("\(feel.key.name) · \(feel.tempo) BPM").font(AppFont.bodySmall).opacity(0.78)
            }
            .foregroundStyle(.white)
            .padding(16)
            .frame(maxWidth: .infinity, minHeight: 150, maxHeight: 150, alignment: .leading)
            .background(Stage.gradient(for: feel), in: shape)
            .overlay(shape.strokeBorder(.white, lineWidth: selected ? 3 : 0))
            // A coloured glow under the picked tile.
            .shadow(color: selected ? Stage.colours(for: feel)[0].opacity(0.7) : .clear, radius: 14, y: 4)
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

struct FeelStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { FeelStepView().padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
