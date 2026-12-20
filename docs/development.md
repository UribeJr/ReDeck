# Build and install ReDeck

[ReDeck](../README.md) · [Setup](#set-up-the-tools) · [Install](#install-the-debug-build) · [Tests](#run-the-tests) · [Screenshots](#capture-the-guide-screenshots) · [Hardware](#check-a-handheld) · [Audio](#audio-assets) · [Release](#build-an-unsigned-release)

## Set up the tools

Install Git and a Java Development Kit (JDK) 17. In Android Studio's SDK Manager, install Android SDK Platform 34, Build Tools 34.0.0 and Platform Tools. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to the SDK. Put the SDK's `platform-tools` directory on your PATH.

The wrapper downloads Gradle 8.11.1. The first build needs network access for Gradle and the dependencies. The installed app works offline.

Clone the public repository into a new folder.

```sh
git clone https://github.com/UribeJr/ReDeck.git
cd ReDeck
java -version
./gradlew assembleDebug
```

The Java version should start with 17. Gradle should print `BUILD SUCCESSFUL` and write `app/build/outputs/apk/debug/app-debug.apk`. You can also open the repository root in Android Studio. Select JDK 17 as the Gradle JDK and run the **app** configuration.

## Install the debug build

Use a dedicated test device or emulator. The default debug build and GitHub APK both use `org.redeck` with different signing keys. For a separate **ReDeck Preview** app with its own empty library, build with `./gradlew -PredeckPreview=true assembleDebug`. **Keep your personal installation intact.** Use the [signed APK](../README.md#install-or-update) for upgrades.

On a test handheld, enable USB debugging in Developer options. Connect the device and approve your computer's key. Alternatively, start a landscape Android emulator. Use one device at a time for the commands below.

```sh
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W org.redeck/.MainActivity
```

Look for one device with status `device`, then `Success` and `Status: ok`. The first screen shows games or **Manage library**.

| Symptom | Fix |
| --- | --- |
| SDK location not found | Check `ANDROID_HOME` points at the SDK root. Android Studio can also set `sdk.dir` in the ignored `local.properties` file. |
| Gradle uses a different JDK | Check the Gradle JDK in Android Studio and `JAVA_HOME` in the terminal. |
| ADB shows `unauthorized` | Unlock the handheld and approve the debugging prompt. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed app uses a different certificate. Use the original key or a separate emulator. Uninstalling deletes library settings and imported art. |

## Run the tests

From the repository root, run the local checks first.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

The [JVM suite](../app/src/test/java/org/redeck/LibraryTest.kt) checks reconciliation, filtering, sorting, analog-stick input and the saved Porcelain preference. Open `app/build/reports/tests/testDebugUnitTest/index.html` for results and `app/build/reports/lint-results-debug.html` for lint findings.

Use a dedicated emulator or test device for Android tests. Gradle installs and removes test packages. Keep personal library data off the test device.

```sh
./gradlew connectedDebugAndroidTest
```

The [Android tests](../app/src/androidTest/java/org/redeck) exercise rapid directional input, changing shelves before launch, swapped buttons, renaming, hiding, manual inclusion, artwork and database persistence. The screenshot fixture uses six fictional games. It never inserts those entries into the real library.

Version 0.2.1 has four JVM tests and nine Android tests, including checks for controller focus across themes, cue timing and independent sound settings. The reference emulator uses Android 13, a 1334 × 750 landscape display and 320 dpi. A successful run ends with `BUILD SUCCESSFUL`.

## Capture the guide screenshots

Use a dedicated landscape emulator. The [preview test](../app/src/androidTest/java/org/redeck/ShelfPreviewTest.kt) renders the same six fictional games in each theme. It also opens the settings, audio, rename and artwork panels with controller input. The fixture enables the release music controls for the screenshot, even when the local build omits the recording.

Run these commands from the repository root in a POSIX shell. Manual installation keeps the preview cache available after the test.

```sh
./gradlew assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class org.redeck.ShelfPreviewTest org.redeck.test/androidx.test.runner.AndroidJUnitRunner
```

After `OK (1 test)`, copy the PNGs to a staging folder. Inspect the covers, selected game, menu labels and edges before replacing the published images.

```sh
mkdir -p dist/screenshots
for name in Graphite GraphiteEmpty Retro Solo Settings Audio Rename Artwork; do
  adb exec-out run-as org.redeck cat "cache/preview/$name.png" > "dist/screenshots/$name.png"
done
```

Use `docs/library.png` for Graphite and `docs/welcome.png` for GraphiteEmpty. The other files use the lowercase preview name in `docs/`, such as `docs/retro.png`. Review [the player guide](playing.md) and update the alt text when the UI changes.

## Check a handheld

Use a Retroid Pocket 4 Pro when available. Record the Android version, build, controller layout and number of games.

1. Check an empty library, an Android-tagged game and a manually added port. Hide the port and add it back.
2. Hold the D-pad and left stick separately. Check repeat speed and confirm that movement stops when you release. Switch shelves and immediately press **A**.
3. Favorite a game, rename it, replace its background and launch it. Return and check focus. Restart ReDeck to check persistence.
4. Cycle through Graphite, Retro and Solo. Confirm that the selected game stays active. Check the empty shelf and a game with only an app icon.
5. Listen on the handheld speakers while scrolling and switching views. Mute the UI and music separately. Check that launching a game pauses music.
6. Remove a test app. Check that its tile disappears and another tile can still launch.
7. With animations on, collect frame data while scrolling through a shelf with custom backgrounds.

```sh
adb shell dumpsys gfxinfo org.redeck reset
# Browse the same row back and forth for 30 seconds.
adb shell dumpsys gfxinfo org.redeck framestats
```

Record the refresh rate, frame count and janky frames. Compare runs on the same device with the same data. The 60 Hz target needs measurements on the handheld.

## Test an in-place update

Use a dedicated emulator with a launchable sample game. For the 0.2.1 regression check, start with the signed [0.2.0 alpha](https://github.com/UribeJr/ReDeck/releases/tag/v0.2.0-alpha).

1. Rename the game, mark it as a favorite and import a cover and a background. Choose Porcelain and turn music off.
2. Open the signed [0.2.1 APK](https://github.com/UribeJr/ReDeck/releases/tag/v0.2.1-alpha) on the same device and choose **Update**. Keep the old installation and its data in place.
3. Restart ReDeck. Check that Retro appears, the title and cover match, the game is still in Favorites and music stays off.
4. Switch to Graphite to check the background. Launch the game and return to confirm selection.

## Audio assets

The [synthesizer](../tools/synthesize_ui.py) generates six mono, 48 kHz, 16-bit WAV files in [res/raw](../app/src/main/res/raw). To regenerate them, run `python3 tools/synthesize_ui.py` from the repository root.

The [listening preview](ui-sounds.wav) uses the original samples in this order — move, snap, confirm, back, favorite and launch. Each cue occupies 32,000 frames including 4,800 silent frames at the start and trailing silence. The preview contains no music.

The optional soundtrack in the 0.2.1 alpha APK is *Lofi Relaxing* by VelarioMusic (Pixabay track 598427). The track is separate from the Apache-licensed source. The repository omits the recording. Source builds work without it and hide the music controls.

To include the same track, obtain a licensed copy, confirm the terms for your distribution and place the AAC audio in `app/src/main/assets/lofi.m4a` before building. This file is ignored by Git. If you substitute another recording, update the credit in `Deck.kt` as well. Verify both mute switches after a cold start. Launch a game to check music pauses and return to check it resumes.

## Build an unsigned release

```sh
./gradlew assembleRelease
```

The output is `app/build/outputs/apk/release/app-release-unsigned.apk`. Sign it with a dedicated release key before distribution. Keep that key and its passwords outside the repository. Android requires a compatible signing certificate for future updates.
