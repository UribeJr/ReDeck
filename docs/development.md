# Build and install ReDeck

[ReDeck](../README.md) · [Setup](#set-up-the-tools) · [Install](#install-the-debug-build) · [Tests](#run-the-tests) · [Hardware](#check-a-handheld) · [Release](#build-an-unsigned-release)

## Set up the tools

Install Git and a Java Development Kit (JDK) 17. In Android Studio's SDK Manager, install Android SDK Platform 34, Build Tools 34.0.0 and Platform Tools. Set `JAVA_HOME` to the JDK and `ANDROID_HOME` to the SDK. Put the SDK's `platform-tools` directory on your PATH.

The wrapper downloads Gradle 8.11.1. The first build needs network access for Gradle and the dependencies. The installed app works offline.

Clone from a directory where you want a new ReDeck folder. Use your GitHub credentials if prompted.

```sh
git clone https://github.com/UribeJr/ReDeck.git
cd ReDeck
java -version
./gradlew assembleDebug
```

The Java version should start with 17. Gradle should print `BUILD SUCCESSFUL` and write `app/build/outputs/apk/debug/app-debug.apk`. You can also open the repository root in Android Studio. Select JDK 17 as the Gradle JDK and run the **app** configuration.

## Install the debug build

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

The [JVM suite](../app/src/test/java/org/redeck/LibraryTest.kt) checks reconciliation, filtering, sorting and analog-stick input. Open `app/build/reports/tests/testDebugUnitTest/index.html` for results and `app/build/reports/lint-results-debug.html` for lint findings.

Use a dedicated emulator or test device for Android tests. Gradle installs and removes test packages. Keep personal library data off the test device.

```sh
./gradlew connectedDebugAndroidTest
```

The [Android tests](../app/src/androidTest/java/org/redeck) exercise rapid directional input, changing shelves before launch, swapped buttons, renaming, hiding, manual inclusion, artwork and database persistence. The screenshot fixture uses six fictional games. It never inserts those entries into the real library.

Version 0.2.0 has three JVM tests and nine Android tests, including checks for controller focus across themes, cue timing and independent sound settings. The reference emulator uses Android 13, a 1334 × 750 landscape display and 320 dpi. A successful run ends with `BUILD SUCCESSFUL`.

## Check a handheld

Use a Retroid Pocket 4 Pro when available. Record the Android version, build, controller layout and number of games.

1. Check an empty library, an Android-tagged game and a manually added port. Hide the port and add it back.
2. Hold the D-pad and left stick separately. Check repeat speed and confirm that movement stops when you release. Switch shelves and immediately press **A**.
3. Favorite a game, rename it, replace its background and launch it. Return and check focus. Restart ReDeck to check persistence.
4. Remove a test app. Check that its tile disappears and another tile can still launch.
5. With animations on, collect frame data while scrolling through a shelf with custom backgrounds.

```sh
adb shell dumpsys gfxinfo org.redeck reset
# Browse the same row back and forth for 30 seconds.
adb shell dumpsys gfxinfo org.redeck framestats
```

Record the refresh rate, frame count and janky frames. Compare runs on the same device with the same data. The 60 Hz target needs measurements on the handheld.

## Audio assets

The six original UI sounds ship as short mono WAV files. To regenerate them, run `python3 tools/synthesize_ui.py` from the repository root.

The optional soundtrack in the 0.2.0 alpha APK is *Lofi Relaxing* by VelarioMusic (Pixabay track 598427). The track is separate from the Apache-licensed source. The repository omits the recording. Source builds work without it and hide the music controls.

To include the same track, obtain a licensed copy, confirm the terms for your distribution and place the AAC audio in `app/src/main/assets/lofi.m4a` before building. This file is ignored by Git. If you substitute another recording, update the credit in `Deck.kt` as well. Verify both mute switches after a cold start. Launch a game to check music pauses and return to check it resumes.

## Build an unsigned release

```sh
./gradlew assembleRelease
```

The output is `app/build/outputs/apk/release/app-release-unsigned.apk`. Sign it with a dedicated release key before distribution. Keep that key and its passwords outside the repository. Android requires a compatible signing certificate for future updates.
