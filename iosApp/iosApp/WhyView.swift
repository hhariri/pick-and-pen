import SwiftUI
import PickAndPenCore

/// "Why does this work?": the circle of fifths focused on your song. Your key is in the middle,
/// the chords you use are ringed, and each one gets a sentence on the job it does.
/// The explanations come from the shared Kotlin code (WhyItWorks), so every app says the same thing.
struct WhyView: View {
    @EnvironmentObject private var model: AppModel
    let onExploreKeys: () -> Void

    var body: some View {
        let song = model.song
        ScrollView {
            if let key = song.key {
                VStack(alignment: .leading, spacing: 0) {
                    Text(key.name).font(AppFont.display).foregroundStyle(Stage.text)
                    Text(Music.shared.whySummary(song: song))
                        .font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.top, 6)

                    WheelView(selectedKey: key, song: song) { tapped in
                        model.sound.play(chord: Music.shared.homeChord(key: tapped))
                    }
                    .frame(maxWidth: 480)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 16)

                    GlassPanel {
                        SectionLabel("Reading the circle").padding(.bottom, 6)
                        Text("Keys next to each other on the circle share all but one note. Your key's chords all live in the lit slices around it, and the ones your song uses have a white ring. Chords close together on the circle share notes, so moving between them sounds smooth.")
                            .font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    SectionLabel("Your chords").padding(.top, 20).padding(.bottom, 8)
                    VStack(spacing: 10) {
                        ForEach(Music.shared.whyChords(song: song), id: \.self) { item in
                            ChordCard(item: item) { model.sound.play(chord: item.chord) }
                        }
                    }

                    HStack {
                        Text("Curious about other keys?").font(AppFont.bodyMedium).foregroundStyle(Stage.subtleText)
                        Spacer()
                        PillButton(title: "Explore every key", action: onExploreKeys)
                    }
                    .padding(.top, 20)
                }
                .padding(20)
            }
        }
        .stageBackground()
        .navigationTitle("Why does this work?")
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct ChordCard: View {
    let item: ChordExplained
    let action: () -> Void

    var body: some View {
        let isHome = item.role == "Home"
        Button(action: action) {
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 12) {
                    Text(item.numeral)
                        .font(AppFont.label)
                        .foregroundStyle(isHome ? Stage.onTonic : Stage.onInKey)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(isHome ? Stage.tonic : Stage.inKey, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                    VStack(alignment: .leading, spacing: 2) {
                        Text("\(item.chord.symbol) · \(item.role)").font(AppFont.titleMedium).foregroundStyle(Stage.text)
                        Text(item.sections.joined(separator: " and ") + (item.inKey ? "" : " · borrowed"))
                            .font(AppFont.labelMedium).foregroundStyle(Stage.subtleText)
                    }
                }
                Text(item.why).font(AppFont.bodyMedium).foregroundStyle(Stage.text)
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Stage.glass, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityHint("Plays the chord")
    }
}

struct WhyView_Previews: PreviewProvider {
    static var previews: some View {
        NavigationStack { WhyView(onExploreKeys: {}) }
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
