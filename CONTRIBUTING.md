# Contributing to Song Sketchpad

Thanks for having a look. Song Sketchpad is about learning and teaching guitar: helping people understand how music works, so they can work things out for themselves. Contributions are welcome, big or small.

## Ways to help

- **Try it and tell me what's confusing.** The app is aimed at people who know a few chords and want to write something. If a step loses you, that's a bug. Open an issue.
- **Music.** New starter progressions, rhythm patterns or better explanations in "Why does this work?" are some of the most useful things you can add, and you don't need to know much Compose to do it.
- **Platforms.** iOS and web are the newest and least tested. If you have an iPhone or use Safari, reports are gold.
- **Code.** Bugs, tidy-ups, new features. For anything big, open an issue first so we can agree on the shape before you spend a weekend on it.

## Getting set up

Everything you need is in the [README](README.md): Android Studio for Android, Xcode for iOS, and plain Gradle for desktop and web.

The quickest loop is the desktop app:

```
./gradlew :shared:run
```

Before opening a pull request, run the tests:

```
./gradlew :core:jvmTest :shared:jvmTest
```

## Before you build a feature

Read the [design principles](README.md#design-principles) in the README. The short version: the app teaches people to understand music, not memorise it, so every feature should be able to explain why it works, right where it shows up.

## How the code is organised

The music logic lives in `core` and runs on every platform. The screens live in two places: Compose in `shared` (Android, desktop, web) and SwiftUI in `iosApp` (iPhone). A change to how a screen looks or behaves usually needs making in both, so please say in your pull request if you only did one, and someone can pick up the other. The README has a table of what lives where.

A few house rules:

- **Theory stays pure.** `theory/` and `song/` have no UI and no platform code. That's what makes them easy to test, so keep it that way.
- **Test the music.** New progressions, patterns or theory get a test in `core/src/commonTest`. Tests that read files go in `jvmTest`.
- **Every screen gets a preview.** Add an `@Preview` in `ui/Previews.kt` for any new screen or state. Previews use `SilentSound`, so they never try to play audio.
- **Plain words in the app.** The target user knows a few chords, not music theory. Explain things the way you would to a friend with a guitar.
- **Keep the comments.** The code is written to be read and learned from. If something isn't obvious, say why in a short comment.

## Pull requests

1. Fork the repo and create a branch from `main`.
2. Keep each pull request to one idea. Small ones get reviewed faster.
3. Make sure `./gradlew :core:jvmTest :shared:jvmTest` passes, and that the Android app still builds (`./gradlew :androidApp:assembleDebug`).
4. If you changed a screen, add a screenshot to the pull request.

## iOS signing (please read before committing from Xcode)

When you pick a signing team in Xcode, it writes your Team ID into `iosApp/iosApp.xcodeproj/project.pbxproj`. Please don't commit that. Put it in `iosApp/Configuration/Local.xcconfig` instead, which git ignores:

```
TEAM_ID=YOURTEAMID
```

The README explains how to find your Team ID.

## Sound samples

The guitar samples come from free soundfonts under Creative Commons licences (see [NOTICE](NOTICE)). If you add or replace samples, they must come with a licence that allows redistribution, and you need to credit them in `NOTICE` and the README.

## Licence

By contributing, you agree that your contributions are licensed under the [Apache License 2.0](LICENSE), the same as the rest of the code.

## Code of conduct

Be kind. This project follows the [Contributor Covenant](CODE_OF_CONDUCT.md).
