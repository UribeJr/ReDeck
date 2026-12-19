# ReDeck

**Your games. One deck.**

**[Download the Android APK · v0.2.1-alpha · 13.6 MiB](https://github.com/UribeJr/ReDeck/releases/download/v0.2.1-alpha/ReDeck-0.2.1-alpha.apk)** · [Release notes and checksum](https://github.com/UribeJr/ReDeck/releases/tag/v0.2.1-alpha)

ReDeck brings your installed Android games, native ports, recompilations and decompilations together on one horizontal shelf. Move through the artwork with a controller and press **A** to play. When you return, the same game stays selected.

![ReDeck on Android 13 with Cloudbound selected on a six-game shelf](docs/library.png)

*Android 13 emulator, 1334 × 750. The six fictional games and their covers are test fixtures. Your shelf uses apps installed on your device.*

[Player guide](docs/playing.md) · [Build and test](docs/development.md) · [Architecture](docs/architecture.md) · [Contribute](CONTRIBUTING.md)

## Try ReDeck

ReDeck runs in landscape on **Android 8.0 or newer**. It works offline without an account and leaves your Android Home app in place. You supply the games. ReDeck doesn't install APKs, load ROMs or emulate consoles.

Download the APK above on your handheld. Open **Files → Downloads**, select **ReDeck-0.2.1-alpha.apk** and tap **Update**. For a first install, tap **Install**. If Android prompts you, allow installation from that source. You can turn this permission off again after installation.

Updating from an earlier GitHub alpha keeps your game names, artwork, favorites and preferences. If you used Porcelain, your shelf opens in Retro automatically.

**Keep ReDeck installed and leave its storage intact.** If Android reports a signature conflict, stop and check the [signing and upgrade notes](https://github.com/UribeJr/ReDeck/releases/tag/v0.2.1-alpha). To build from source, follow the [developer guide](docs/development.md).

1. Open **ReDeck**. Games that Android recognizes appear automatically.
2. Missing a port? Press **Start → Manage library**, select the app with **A**, then press **B** to return.
3. Move left or right and press **A** to launch. On a touchscreen, tap a tile and then **Play**.

## Make the shelf yours

Open **Start → Theme** and press **A** to cycle through Graphite, Retro and Solo. Press **B** to close Settings. ReDeck remembers the theme and keeps the current game selected.

[Compare the shelf themes](docs/playing.md#choose-a-theme)

| Control | Action |
| --- | --- |
| D-pad or left stick | Browse games and menus |
| A / B | Play or confirm / go back |
| X | Add or remove a favorite |
| Y | Rename, change artwork or hide the selected game |
| L1 / R1 | Switch between All games, Favorites and Recently played |
| Start | Open settings and library management |

Open **Start → Audio** to mute the UI sounds or the lo-fi soundtrack independently. Each has Low, Medium and High volume settings. Music pauses when you launch a game.

Use **Start → Confirm button** to swap A and B. See the [player guide](docs/playing.md) for artwork sizes, sorting, troubleshooting and touch controls.

## Project status

The primary hardware target is the **Retroid Pocket 4 Pro**. The Android 13 emulator covers library detection, launching, returning, controller navigation and persistence. Physical controller behavior and sustained frame timing still need verification on the handheld. The [device checklist](docs/development.md#check-a-handheld) explains how to help.

- [Privacy and local storage](docs/privacy.md) explains what ReDeck reads and what happens when you uninstall a game.
- [Architecture](docs/architecture.md) follows a game from Android's launcher query to the shelf.
- [Contributing](CONTRIBUTING.md) covers bug reports, code changes and testing.
- [Security](SECURITY.md) explains how to report sensitive issues privately.
- [Changelog](CHANGELOG.md) lists changes by version.

## License

ReDeck source uses the [Apache License 2.0](LICENSE). Manrope ships under the [SIL Open Font License 1.1](app/src/main/assets/Manrope-LICENSE.txt). The landscape and fictional test covers were generated for this project.

The v0.2.1-alpha APK includes *Lofi Relaxing* by VelarioMusic (Pixabay track 598427). The recording is separate from the Apache-licensed source and is omitted from Git. See [audio assets](docs/development.md#audio-assets) for source builds.
