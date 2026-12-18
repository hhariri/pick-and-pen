# Screens

Every screen in Song Sketchpad, in the order you meet them. These are rendered from the `@Preview` functions in `shared/src/commonMain/.../ui/Previews.kt`, so they show exactly what the app draws. To refresh them, change the previews and re-render.

These are the Compose screens, as Android, desktop and the web show them. The iPhone app is native SwiftUI with the same look and the same steps, but it uses iOS's own controls in places: a menu for the key, a stepper for the tempo, segmented pickers for the scale and in Settings, and the share sheet for the MIDI file.

[Back to the README](../README.md)

## 1. Pick a feel

Four feels, each with a starting key and tempo. Once you pick one, you can change the key and the tempo.

<img src="screens/01-feel.jpg" width="300" alt="Pick a feel"> <img src="screens/02-feel-picked.jpg" width="300" alt="Feel picked, with key and tempo">

## 2. Pick a progression

Starter progressions for your feel, written as chords and as Roman numerals, with a line on why each one works. Tap play to hear it loop; the bar that's playing lights up.

<img src="screens/03-progression.jpg" width="300" alt="Pick a progression">

## 3. Build the song

Chorus suggestions that contrast with your verse (and say how), then the song layout. Reorder sections with the arrows or the drag handle, add an intro, solo or outro, and play the whole thing.

<img src="screens/04-build-the-song.jpg" width="300" alt="Build the song">

## 4. Pick a rhythm

Strum or fingerpick first. Strum patterns are drawn as down and up arrows on the beat; fingerpicking patterns as a mini tab. Patterns that suit your feel get a badge.

<img src="screens/05-rhythm-strum.jpg" width="300" alt="Strum patterns"> <img src="screens/06-rhythm-fingerpick.jpg" width="300" alt="Fingerpicking patterns">

## 5. Play over it

Your whole song loops with your rhythm while the fretboard shows the scale: pentatonic, blues or the full scale. Roots are gold, and the notes of the chord playing right now get a white ring that follows the song. Tap any note to hear it over the loop.

Left-handed (from Settings) mirrors the neck, with the nut on the right.

<img src="screens/07-play-right-handed.jpg" width="300" alt="Fretboard, right-handed"> <img src="screens/08-play-left-handed.jpg" width="300" alt="Fretboard, left-handed">

## 6. Take it away

A summary of your song, what goes in the MIDI file, a save button, and the steps to finish it in GarageBand.

<img src="screens/09-export.jpg" width="300" alt="Export to MIDI">

## Why does this work?

Opened from **Why?** on any step. The circle of fifths centred on your key, with the chords your song uses ringed in white, then a card per chord: the job it does, the notes it shares with home, and whether it's borrowed from outside the key. Blues songs get an extra note on why the 7ths sound bluesy.

<img src="screens/10-why-minor.jpg" width="300" alt="Why does this work, minor song"> <img src="screens/11-why-blues.jpg" width="300" alt="Why does this work, blues">

From there, **Explore every key** opens the free circle of fifths: tap any key to see and hear its chords.

<img src="screens/13-circle-of-fifths.jpg" width="300" alt="Circle of fifths">

## Settings

Left- or right-handed fretboard, and three recorded acoustic guitars with a button to hear each one.

<img src="screens/12-settings.jpg" width="300" alt="Settings">

## On the web

The same app in a browser, compiled to WebAssembly. This one is a real screenshot from Chromium.

<img src="screens/14-web-browser.jpg" width="300" alt="The web version in a browser">
