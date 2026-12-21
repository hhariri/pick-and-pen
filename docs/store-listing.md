# Store listing

Copy for Google Play and the App Store. Paste the text inside each block as it is: both stores show plain text, so there's no Markdown in it.

## Short description (Google Play, 80 characters max)

```
Learn guitar theory and practise playing, then write songs of your own.
```

## Subtitle (App Store, 30 characters max)

```
Learn guitar, write songs
```

## Promotional text (App Store, 170 characters max)

```
For guitarists who know a few chords. Learn how music works, practise it on the guitar, and write your own songs.
```

## Full description (Google Play 4,000 / App Store 4,000 characters max)

```
You know a few chords. Maybe you can strum along to a song or two. But when you try to write something of your own, or work out why a song sounds the way it does, you get stuck.

Pick & Pen is for that moment.

It teaches you how guitar music fits together, one small idea at a time, so you can work things out yourself. Every idea comes with sound, so you hear it before you read about it, and you can ask "why?" wherever you are.

Then you put it to use. You practise each idea on the guitar and use it straight away in songs you write yourself. When a song is ready, you can take it into GarageBand or any other music app and keep going.

There's nothing to pass or fail. The aim is that one day you won't need the app at all.

Pick & Pen works for left- and right-handed players. It works offline, with no accounts, no ads and no tracking. It's free and open source.
```

## Keywords (App Store, 100 characters max, comma separated)

```
guitar,chords,songwriting,intervals,learn guitar,left handed,progression,circle of fifths,midi,song
```

## Links

- Privacy policy: https://hadihariri.com/pick-and-pen/privacy/
- Source code: https://github.com/hhariri/pick-and-pen

## Screenshots

Eight screens in `docs/store/screenshots/`, one folder per store:

- `google-play/`: 1080 x 1920, for phone screenshots on Google Play.
- `app-store/`: 1320 x 2868, the 6.9-inch iPhone size App Store Connect asks for.

They're drawn from the Compose screens, so they show the Android version. To make them again after the screens change:

```
./gradlew :shared:jvmTest --tests '*StoreScreenshots*' -Pscreenshots
```

The list of screens is in `shared/src/jvmTest/kotlin/com/hadihariri/pickandpen/store/StoreScreenshots.kt`.

## Icon and feature graphic

- `docs/store/icon-512.png`: 512 x 512, the Google Play app icon.
- `docs/store/feature-graphic.png`: 1024 x 500, the Google Play feature graphic.

Both come from the app icon's chord shape. To redraw them: `python3 docs/store/make_store_art.py .`
