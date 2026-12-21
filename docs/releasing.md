# Releasing

How versions, store releases and tags work for Pick & Pen.

## Version name

- Format is major.minor.patch, starting at **0.1.0**.
- Bump the **patch** (0.1.0 to 0.1.1) for fixes only.
- Bump the **minor** (0.1.x to 0.2.0) when new features ship.
- Go to **1.0.0** when the app leaves testing.
- It lives in `versionName` in `androidApp/build.gradle.kts` and `CFBundleShortVersionString` in `iosApp/iosApp/Info.plist`. Keep both the same.

## Version code

- One counter that goes up by 1 with **every upload** to a store, whatever changed. Stores refuse a number they've seen before, even for a build you threw away.
- It lives in `versionCode` in `androidApp/build.gradle.kts` and `CFBundleVersion` in `iosApp/iosApp/Info.plist`. Use the same counter for both.

## Store release name

Type the version name, such as `0.1.0`, over Play's suggested name ("1 (0.1)" style).

## Each release, step by step

1. Raise `versionCode` (and `CFBundleVersion`) by 1. Change the version name if this release needs a new one.
2. Add an entry at the top of `docs/release-notes.md`, headed `## <version name> (versionCode <n>)`, with the store text in a block. Play allows 500 characters per language.
3. Commit and push to main.
4. Build the bundle: `./gradlew :androidApp:bundleRelease` (signing is set up in the README, "Releasing to Google Play"). Release builds go through R8, so before uploading, run `./gradlew :androidApp:installRelease` on the emulator and check the app opens, plays sound and keeps a saved song after a restart. The R8 mapping file is inside the bundle, and Play picks it up on its own.
5. Upload `androidApp/build/outputs/bundle/release/androidApp-release.aab`, name the release with the version name, and paste the release notes.
6. Tag the commit you built from and push the tag:
   `git tag v0.1.0 && git push origin v0.1.0`

Play warns that the bundle has native code without debug symbols. Those libraries come prebuilt and stripped from AndroidX (graphics path and DataStore), so there are no symbols to send. The warning is safe to ignore.
