# Song Sketchpad

A guitar learning app for people who know a few chords. It teaches you how music works, so you can work things out yourself, and you learn by writing songs.

The app opens on **Home**: your next lesson, and one card per skill.

Two lessons so far, each a handful of pages to tap, hear and look at, with nothing to pass or fail:

- **Intervals.** One fret is one step; an interval is a distance; the distances that matter (3, b3, 5, b7, octave); how neighbouring strings connect (the 5th-fret tuning trick); the same interval on the next string; then a barre chord built from those moves.
- **Chords.** Take open E apart, with every dot labelled by its job (R, 3, b3, 5, b7); the chord's name is its recipe; change one note to get Em or E7; pick a root and recipe and build your own shape, which the app names; the same chord in several places; then a loop with the labels on.

Every neck and chord chart follows the left- or right-handed setting.

**Compose** is where you put it to use. It walks you from "I want to write something sad" to a finished song idea you can take into GarageBand:

1. **Pick a feel.** Sad, bluesy, uplifting or epic. It sets a starting key and tempo, and you can change both.
2. **Pick a progression.** Starter progressions for your feel, each with a line on why it works. Tap to hear it loop.
3. **Build the song.** Chorus suggestions that contrast with your verse, then put verses, choruses, intro, solo and outro in order.
4. **Pick a rhythm.** Strum or fingerpick first, then a pattern, drawn as strum arrows or a mini tab.
5. **Play over it.** The whole song loops while the fretboard shows the pentatonic, blues or full scale. Notes of the chord playing right now are ringed. Left-handed players get a mirrored neck.
6. **Take it away.** Save the song as a MIDI file (guitar, bass, tempo and section markers) and open it in GarageBand.

At any point, **Why?** opens the circle of fifths focused on your song: your chords ringed on the wheel, and a sentence on the job each one does.

**Settings:** left- or right-handed fretboard, and three recorded acoustic guitars to choose from (Warm, Bright, Full).

It runs on **Android, iPhone, desktop and the web**. The music logic (theory, suggestions, sound, MIDI) is one Kotlin codebase that every version shares. Android, desktop and the web share a Compose Multiplatform UI on top of it, and the iPhone app has its own native SwiftUI screens. Home and the lessons are on Android, desktop and the web so far; the iPhone app still opens straight into Compose.

<img src="docs/screens/01-feel.jpg" width="200" alt="Pick a feel"> <img src="docs/screens/05-rhythm-strum.jpg" width="200" alt="Pick a rhythm"> <img src="docs/screens/08-play-left-handed.jpg" width="200" alt="Play over it, left-handed"> <img src="docs/screens/10-why-minor.jpg" width="200" alt="Why does this work?">

Every screen is in **[docs/SCREENS.md](docs/SCREENS.md)**.

## Design principles

Song Sketchpad is a learning app first. Writing songs is how you learn, and the goal is that one day you don't need the app. Every feature should follow these:

1. **Understand, then do.** Anything the app shows can answer "why?" right where it appears, in a line or two and with sound where it helps. "Why" lives on every screen, never in a separate corner.
2. **Guess before we tell.** Ask first ("which note makes this minor?"), explain after. Working something out sticks far better than being told.
3. **Help fades.** Labels, hints and suggestions step back as you get things right, and come back when you slip.
4. **Rules over shapes.** Teach the formula (1 b3 5) and let the shapes follow. One idea should unlock ten chords.
5. **Use it straight away.** Every idea ends in your own music: a song, a loop, a solo.
6. **Ears first.** You hear every idea before you read about it.

If a new feature only gives people something to memorise, it doesn't fit yet.

## Running it

| Platform | How | Shared with others? |
|---|---|---|
| Android | Android Studio, emulator or phone | Free: send the APK |
| Desktop | `./gradlew :shared:run` | Free, as an installer (not set up yet) |
| Web | `./gradlew :shared:wasmJsBrowserDevelopmentRun` | Free: host the files anywhere |
| iPhone | Xcode | Your own phone for free (7 days at a time), others need a paid Apple account |

### Android

1. Install [Android Studio](https://developer.android.com/studio) (the latest stable).
2. Open this folder in Android Studio (**File > Open**). Let Gradle sync finish. If it asks to install a missing SDK platform (API 37.2), say yes.
3. Create an emulator: **Tools > Device Manager > + > Create Virtual Device**. Pick **Pixel 9**, then the newest system image marked *arm64-v8a* (Apple Silicon) and click **Finish**.
4. At the top of the window, pick **androidApp** in the run configuration dropdown and your Pixel in the device dropdown. Press the green ▶.

To get a file off the emulator (an exported MIDI file, say): **View > Tool Windows > Device Explorer**, open `sdcard/Download`, right-click the file and choose **Save As**.

### Desktop

```
./gradlew :shared:run
```

The same app in a window. The quickest way to try a change, and the easiest way to test MIDI export, because it saves straight to your Mac.

### Web

```
./gradlew :shared:wasmJsBrowserDevelopmentRun
```

This opens the app in your browser. The web version is Kotlin compiled to WebAssembly (Kotlin/Wasm), with the same Compose screens drawn on a canvas. It works in current Chrome, Firefox and Safari, including Safari on iPhone. Settings and your song are kept in the browser's local storage.

To publish it:

```
./gradlew :shared:wasmJsBrowserDistribution
```

Then upload the folder `shared/build/dist/wasmJs/productionExecutable` to any static host. The quickest is [Netlify Drop](https://app.netlify.com/drop): drag the folder onto the page and you get a link. The first visit downloads a few MB (the app plus one guitar sound), and the browser caches it after that.

### iPhone

1. Install **Xcode** from the Mac App Store and open it once, so it can finish setting up and download the iOS simulator.
2. Open `iosApp/iosApp.xcodeproj` in Xcode (double-click it in Finder).
3. At the top of the window, pick an iPhone simulator (e.g. iPhone 17) and press ▶. The first build takes a few minutes, because Gradle compiles all the Kotlin for iOS. Later builds are much quicker.

On your own iPhone:

1. **Xcode > Settings > Accounts**: add your Apple ID. This gives you a free "Personal Team".
2. Click the blue **iosApp** project in the sidebar, then the **iosApp** target under TARGETS, then **Signing & Capabilities**, and pick your Personal Team.
3. Xcode has now written your Team ID into `project.pbxproj`. Keep it out of git: run `git diff iosApp`, copy the ID from the `DEVELOPMENT_TEAM = ...` line into a new file `iosApp/Configuration/Local.xcconfig` as `TEAM_ID=THEID`, then `git checkout iosApp/iosApp.xcodeproj` to undo Xcode's change. `Local.xcconfig` is ignored by git, and Xcode reads your team from it from then on.
4. Plug the iPhone in, trust the Mac, and pick the phone at the top of Xcode. If signing says "no devices", press **Try Again** now that the phone is connected.
5. On the phone, turn on **Settings > Privacy & Security > Developer Mode** (it restarts).
6. Press ▶. The first time, trust yourself on the phone under **Settings > General > VPN & Device Management**.

With a free account the app stops opening after 7 days; press ▶ again to reinstall.

The iPhone app is native SwiftUI (`iosApp/iosApp/`), with the same Stage look and the same steps. Everything below the screens comes from Kotlin: Xcode's "Compile Kotlin" build phase builds the `core` module into `SketchpadCore.framework`, and Swift uses it with `import SketchpadCore`. The same phase copies the guitar samples and the font into the app. Each SwiftUI screen has an Xcode preview (the canvas on the right, **Editor > Canvas**).

### Previews

For the Compose screens, open `shared/src/commonMain/.../ui/Previews.kt` in Android Studio and switch the editor to **Split** or **Design** (buttons at the top right). Every screen renders there without running the app. Previews use `SilentSound`, so nothing tries to play audio inside the IDE.

### Tests

```
./gradlew :core:jvmTest :shared:jvmTest
```

The music logic's tests are in `core`, so they cover the iPhone app too.

## How it fits together

Two modules, in layers:

- **`core`**: everything that isn't UI. Music theory, the song model, suggestions and explanations, sound, MIDI export, saving, and the view models that hold the flow's state. Every app uses it.
- **`shared`**: the Compose UI on top of `core`, for Android, desktop and the web.
- **`iosApp`**: the native SwiftUI UI on top of `core`, for iPhone and iPad.

Each platform only supplies the few things that are truly different, through Kotlin's `expect`/`actual` or its own UI code:

| | Android | iOS | Desktop | Web |
|---|---|---|---|---|
| Screens | Compose (`shared`) | SwiftUI (`iosApp`) | Compose (`shared`) | Compose (`shared`) |
| Audio player | AudioTrack | AVAudioEngine | javax.sound | Web Audio API |
| Saving the MIDI file | System "save as" picker | Share sheet | Save window | Browser download |
| Where settings and the song are kept | DataStore file | DataStore file | DataStore file | Browser local storage (DataStore) |
| Entry point | `androidApp/` | `iosApp/iosApp/iOSApp.swift` | `Main.kt` | `Main.kt` + `index.html` |

```
core/src/commonMain/.../
  theory/          Music theory: notes, keys, chords (incl. 7ths), Roman numerals, the circle of fifths, the fretboard
  song/            The song you're building (SongDraft, sections), feels, starter progressions, chorus suggestions,
                   rhythm patterns (Rhythm.kt), and WhyItWorks (the chord explanations)
  audio/           Playback: guitar samples, a fallback synth, LoopRenderer (song + rhythm to one looping buffer,
                   with human timing), Reverb, ChordSound
  export/          MidiWriter: the song as a Standard MIDI File
  storage/         AppStorage: one DataStore holding settings and the current song (as JSON)
  settings/        Settings (handedness, guitar sound) and SettingsViewModel
  flow/            FlowViewModel: the guided flow's state (which step, the song so far) and every action on it
core/src/iosMain/.../ios/   What Swift talks to: SketchpadApp (state, sound, settings) and Music (questions screens ask)
core/src/{androidMain,iosMain,jvmMain,wasmJsMain}/   The audio player for each platform
core/src/commonTest/      Tests for theory, rhythm, audio maths, MIDI, the flow view model
core/src/jvmTest/         Tests that touch files (settings, the saved song)

shared/src/commonMain/.../
  ui/Theme.kt      Colours, gradients and the Space Grotesk font (the "Stage" look)
  ui/components/   Shared pieces: StepScaffold (the template every step uses), glass panels, buttons
  ui/App.kt        Navigation between the screens
  ui/flow/         The guided steps, one composable per step
  ui/settings/     The Settings screen
  ui/circle/       "Why does this work?" (WhyScreen) and the free-explore circle of fifths
  ui/Previews.kt   @Preview for every screen
  export/          FileSaver: saving the MIDI file on Android, desktop and web
  composeResources/files/guitar/   The guitar recordings, one folder per sound (raw 16-bit PCM, MIDI 40-76).
                                   The iPhone app bundles these same files.
shared/src/{androidMain,jvmMain,wasmJsMain}/   Entry points and save pickers
androidApp/               The Android shell: Application (creates storage) + one Activity

iosApp/iosApp/
  iOSApp.swift, ContentView.swift   Entry point and navigation
  AppModel.swift   The bridge: watches the Kotlin state and republishes it for SwiftUI
  Theme.swift, Components.swift     The Stage look in SwiftUI, and the shared pieces
  *StepView.swift  The six guided steps
  WhyView.swift, CircleView.swift, WheelView.swift, SettingsView.swift

gradle/libs.versions.toml Every library and plugin version in one place
```

## Milestones

1. ✅ Guided shell, pick a feel (key and tempo), settings with left/right-handed
2. ✅ Pick a progression: starters for your feel, each with why it works, looping playback
3. ✅ Build the song: chorus suggestions that contrast with the verse, reorder sections with arrows or a drag handle, saved between runs
4. ✅ Pick a rhythm: strum or fingerpick first, then a pattern that plays your whole song
5. ✅ Play over it: pentatonic, blues or full scale on a left- or right-handed fretboard, chord tones ringed as the song loops, tap a note to hear it
6. ✅ Take it away: save the song as a MIDI file and open it in GarageBand
7. ✅ Why does this work? The circle of fifths focused on your song, each chord explained
8. ✅ iOS, as a native SwiftUI app on the shared Kotlin core
9. ✅ Web, through Kotlin/Wasm

Along the way: three guitar sounds to choose from, human-feeling strums (timing, dynamics, brightness) and a small-room reverb.

## How it was built

I wrote this app with [Claude Code](https://claude.com/claude-code). I made the product calls (who it's for, the flow, what each step does, how it should look and sound) and reviewed and tweaked the code. Claude wrote most of it. The commit history credits both of us.

## Contributing

Ideas, bug reports and pull requests are welcome, especially new progressions, rhythm patterns and clearer explanations. See [CONTRIBUTING.md](CONTRIBUTING.md) for how to get set up and how the code is organised, and please follow the [code of conduct](CODE_OF_CONDUCT.md).

## Licence

The code is licensed under the [Apache License 2.0](LICENSE).

The guitar samples, the font and the iOS project skeleton come from third parties and keep their own licences, listed in [NOTICE](NOTICE) and below. In short: the Bright samples need a credit (CC BY 3.0), and the Warm and Full samples need a credit and must be shared under the same licence if you redistribute them (CC BY-SA 3.0).

## Credits

Acoustic guitar samples (pick one in Settings) come from three soundfonts, as rendered by [gleitz/midi-js-soundfonts](https://github.com/gleitz/midi-js-soundfonts):

- Warm: Musyng Kite, [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/)
- Bright: FluidR3 GM by Frank Wen, [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)
- Full: FatBoy, [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/)

They were converted to raw 16-bit mono at 32 kHz (`composeResources/files/guitar/<set>/`) and are shared under their original licences.

Font: [Space Grotesk](https://github.com/floriankarsten/space-grotesk), SIL Open Font License 1.1 (see `docs/SpaceGrotesk-OFL.txt`).
