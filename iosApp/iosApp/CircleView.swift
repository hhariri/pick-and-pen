import SwiftUI
import PickAndPenCore

/// The whole circle of fifths, free to explore: tap any key to see and hear its chords.
/// The song-focused version is WhyView; this one is reached from its "Explore every key" button.
struct CircleView: View {
    @EnvironmentObject private var model: AppModel
    @State private var selectedKey: Key
    @State private var selectedChord: DiatonicChord?

    init(startKey: Key) {
        _selectedKey = State(initialValue: startKey)
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                Text(selectedKey.name).font(AppFont.display).foregroundStyle(Stage.text)
                Text(Music.shared.relativeKeyLine(key: selectedKey)).font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)

                WheelView(selectedKey: selectedKey) { key in
                    selectedKey = key
                    selectedChord = nil
                    model.sound.play(chord: Music.shared.homeChord(key: key))
                }
                .frame(maxWidth: 480)
                .padding(.vertical, 16)

                Text("Chords in this key").font(AppFont.label).foregroundStyle(Stage.subtleText).padding(.bottom, 8)
                HStack(spacing: 6) {
                    ForEach(Music.shared.diatonicChords(key: selectedKey), id: \.self) { chord in
                        chip(chord)
                    }
                }

                Text(selectedChord.map { Music.shared.chordNotesLine(chord: $0.chord) }
                     ?? "Tap a chord to hear it and see its notes. Tap the wheel to change key.")
                    .font(AppFont.body)
                    .foregroundStyle(Stage.text)
                    .multilineTextAlignment(.center)
                    .padding(.top, 16)
            }
            .padding(20)
        }
        .stageBackground()
        .navigationTitle("Circle of fifths")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func chip(_ chord: DiatonicChord) -> some View {
        let isTonic = chord.degree == 1
        let isSelected = chord == selectedChord
        let textColour = (isSelected || isTonic) ? Stage.onAccent : Stage.text
        return Button {
            selectedChord = chord
            model.sound.play(chord: chord.chord)
        } label: {
            VStack(spacing: 2) {
                Text(chord.numeral).font(AppFont.make(12))
                Text(chord.chord.shortSymbol).font(AppFont.make(15, weight: 700)).lineLimit(1).minimumScaleFactor(0.7)
            }
            .foregroundStyle(textColour)
            .padding(.vertical, 10)
            .frame(maxWidth: .infinity)
            .background(isSelected ? Stage.text : (isTonic ? Stage.tonic : Stage.glass),
                        in: RoundedRectangle(cornerRadius: 10, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}

struct CircleView_Previews: PreviewProvider {
    static var previews: some View {
        NavigationStack { CircleView(startKey: Music.shared.defaultKey()) }
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
