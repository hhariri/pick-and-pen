import SwiftUI
import PickAndPenCore

/// Step 2: starter progressions for the chosen feel. Tap one to pick it and hear it loop;
/// the chord that's sounding lights up as it plays.
struct ProgressionStepView: View {
    @EnvironmentObject private var model: AppModel
    /// Which card started the loop. The loop itself lives in the Kotlin ChordSound.
    @State private var playing: Progression?
    /// Opens the Keys page that explains I, vi and bVII.
    var onOpenNumbers: (() -> Void)? = nil

    var body: some View {
        let song = model.song
        if let feel = song.feel, let key = song.key {
            VStack(spacing: 14) {
                if let onOpenNumbers {
                    Button {
                        model.sound.stop()
                        onOpenNumbers()
                    } label: {
                        Text("What do I, vi and bVII mean?").font(AppFont.bodyMedium).underline().foregroundStyle(Stage.root)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .buttonStyle(.plain)
                }
                ForEach(Music.shared.starterProgressions(feel: feel), id: \.self) { progression in
                    let isPlaying = playing == progression && model.loop != nil
                    ProgressionCard(
                        progression: progression,
                        key: key,
                        selected: song.progression == progression,
                        accent: Stage.colours(for: feel),
                        playingBar: isPlaying ? model.playingBar : nil,
                        isPlaying: isPlaying,
                        onPick: {
                            Haptics.pick()
                            model.flow.chooseProgression(progression: progression)
                            playing = progression
                            model.sound.loop(
                                chords: Music.shared.chords(progression: progression, key: key),
                                tempo: model.sound.pace.previewTempo(tempo: song.tempo),
                                pattern: Music.shared.rhythm(song: song)
                            )
                        },
                        onStop: {
                            playing = nil
                            model.sound.stop()
                        }
                    )
                }
            }
            // Leaving this step (Next, Back, or opening another screen) stops the music.
            .onDisappear { model.sound.stop() }
        }
    }
}

struct ProgressionStepView_Previews: PreviewProvider {
    static var previews: some View {
        ScrollView { ProgressionStepView().padding(20) }
            .stageBackground()
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
