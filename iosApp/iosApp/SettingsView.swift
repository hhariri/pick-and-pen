import SwiftUI
import PickAndPenCore

/// Settings, as a native iOS form. Each setting is its own section, so adding one later
/// means adding one more section here (and a field in the Kotlin Settings class).
struct SettingsView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let settings = model.settings
        Form {
            SwiftUI.Section {
                Picker("Fretboard", selection: handedness) {
                    ForEach(Music.shared.handednessOptions(), id: \.self) { option in
                        Text(option.label).tag(option)
                    }
                }
                .pickerStyle(.segmented)
                .listRowBackground(Stage.glass)
            } header: {
                Text("Fretboard")
            } footer: {
                Text("Which way round the neck is drawn. Left-handed puts the headstock on the right.")
            }

            SwiftUI.Section {
                Picker("Guitar sound", selection: guitarSound) {
                    ForEach(Music.shared.guitarSounds(), id: \.self) { option in
                        Text(option.label).tag(option)
                    }
                }
                .pickerStyle(.segmented)
                .listRowBackground(Stage.glass)
                HStack {
                    Text(settings.guitarSound.description_)
                    Spacer()
                    // An A minor chord, to compare the sounds. Switching loads in the background,
                    // so a very quick tap straight after switching may still play the previous guitar.
                    Button("Hear it") { model.sound.play(chord: Music.shared.sampleChord()) }
                        .buttonStyle(.bordered)
                }
                .listRowBackground(Stage.glass)
            } header: {
                Text("Guitar sound")
            } footer: {
                Text("Three recorded acoustic guitars. Pick the one you like; the whole app uses it.")
            }

            SwiftUI.Section {
                Picker("Playback speed", selection: playbackSpeed) {
                    ForEach(Music.shared.playbackSpeeds(), id: \.self) { option in
                        Text(option.label).tag(option)
                    }
                }
                .pickerStyle(.segmented)
                .listRowBackground(Stage.glass)
                Text(settings.playbackSpeed.description_)
                    .listRowBackground(Stage.glass)
            } header: {
                Text("Playback speed")
            } footer: {
                Text("How quickly chords and notes follow each other in the lessons and in the chord previews. Your song's own tempo stays as you set it.")
            }

            SwiftUI.Section {
                Toggle(Music.shared.nextChordSettingTitle, isOn: showNextChord)
                    .listRowBackground(Stage.glass)
            } header: {
                Text("Play")
            } footer: {
                Text(Music.shared.nextChordSettingText)
            }

            SwiftUI.Section {
                NavigationLink("About") { AboutView() }
                    .listRowBackground(Stage.glass)
            } footer: {
                Text("Version, source code, credits and licences.")
            }
        }
        .scrollContentBackground(.hidden)
        .stageBackground()
        .navigationTitle("Settings")
    }

    // Two-way connections for the pickers: they read the settings, and write through the view model.
    private var handedness: Binding<Handedness> {
        Binding(get: { model.settings.handedness }, set: { model.settingsModel.setHandedness(handedness: $0) })
    }

    private var playbackSpeed: Binding<PlaybackSpeed> {
        Binding(get: { model.settings.playbackSpeed }, set: { model.settingsModel.setPlaybackSpeed(speed: $0) })
    }

    private var showNextChord: Binding<Bool> {
        Binding(get: { model.settings.showNextChord }, set: { model.settingsModel.setShowNextChord(show: $0) })
    }

    private var guitarSound: Binding<GuitarSound> {
        Binding(get: { model.settings.guitarSound }, set: { model.settingsModel.setGuitarSound(sound: $0) })
    }
}

struct SettingsView_Previews: PreviewProvider {
    static var previews: some View {
        NavigationStack { SettingsView() }
            .environmentObject(AppModel.preview)
            .preferredColorScheme(.dark)
    }
}
