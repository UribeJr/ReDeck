# ReDeck

**Your games. One deck.**

ReDeck is a free, open-source gaming frontend for Android handhelds. Browse your installed Android games, native ports, recompilations and decompilations on one shelf. Press **A** to launch a game. When you return, the same game stays selected.

**[Download ReDeck v0.4.0-alpha for Android](https://github.com/UribeJr/ReDeck/releases/download/v0.4.0-alpha/ReDeck-0.4.0-alpha.apk)** · Android 8.0+ · [Release notes and checksum](https://github.com/UribeJr/ReDeck/releases/tag/v0.4.0-alpha)

![Prism shows Cloudbound’s square cover casting blue light over the ReDeck shelf.](docs/prism.png)

**New in 0.4.0** · Play under artwork-colored light in **Prism**, snap the case into its dock with **Relay**, or preview the **Pulse** stage. Settings now group themes, motion, controls and sound.

[Install or update](#install-or-update) · [Player guide](docs/playing.md) · [Build from source](docs/development.md) · [Changelog](CHANGELOG.md) · [Contribute](CONTRIBUTING.md)

## Install or update

Open the downloaded APK in **Files → Downloads** on your handheld. Android may ask you to allow installs from Files. You can turn that permission off afterward.

- **Already using a GitHub alpha?** Choose **Update**. Your game names, artwork, favorites and settings stay in place. If you used Porcelain, ReDeck opens in Retro automatically.
- **First install?** Choose **Install**, then open ReDeck. Graphite is the default theme.

> [!IMPORTANT]
> If Android reports a signing conflict, stop. **Uninstalling ReDeck or clearing its storage deletes your local changes and imported images.** A development build may need an update signed with its original key. See [local storage and updates](docs/privacy.md#what-stays-on-the-device).

### Launch your first game

1. Open **All games**. ReDeck lists installed apps that Android identifies as games.
2. If a port is missing, press **Start → Manage library**. Choose **+ Add** beside the app, then press **B** to return.
3. Move left or right with the D-pad or left stick. Press **A** to play. On a touchscreen, tap the cover, then **Play**.

ReDeck works offline without an account. It leaves your Android Home app in place. Install games separately. ReDeck has no APK installer, ROM browser or emulation layer.

## Choose a shelf

Press **Start → Appearance → Theme** and choose Graphite, Retro, Solo, Prism or Relay. All five share your library, square covers, crop settings and selection. Pulse lives under Appearance as a separate stage mode.

| Graphite · default | Solo |
| --- | --- |
| ![Graphite with a landscape behind the cartridge row](docs/library.png) | ![Solo with a large cover next to six thumbnails](docs/solo.png) |
| Show a custom background for each game. | Give one cover most of the screen. |

The screenshots show six fictional games on an Android 13 emulator. Your shelf shows the apps on your device. [See the player guide for all themes and Pulse](docs/playing.md#choose-a-theme).

## Make it yours

| From the shelf | What you can do |
| --- | --- |
| **X** | Add or remove a favorite. |
| **L1 / R1** | Switch between All games, Favorites and Recently played. |
| **Y → Rename game** | [Edit the title](docs/playing.md#rename-a-game) without changing the installed app. |
| **Y → Cartridge Workshop** | Preview shell colors and crops, or export and import a look. |
| **Y → Port Card** | Check an installed build, open project notes, or save private device notes. |
| **Y → Artwork** | [Import a cover, background or logo](docs/playing.md#artwork) from the device. |
| **Start → Audio** | [Adjust or mute UI sounds and lo-fi music](docs/playing.md#sound-and-music) independently. |
| **Start → Controls → Confirm button** | Swap A and B. The on-screen hints follow your choice. |

## Development

The primary hardware target is the **Retroid Pocket 4 Pro**. We tested the upgrade from 0.2.0 on an Android 13 emulator. The [handheld checklist](docs/development.md#check-a-handheld) covers physical input, speaker balance and frame timing.

[Build and test](docs/development.md) · [Architecture](docs/architecture.md) · [Report a bug](CONTRIBUTING.md#report-a-bug) · [Privacy](docs/privacy.md) · [Security](SECURITY.md)

## License

ReDeck uses the [Apache License 2.0](LICENSE). Manrope uses the [SIL Open Font License 1.1](app/src/main/assets/Manrope-LICENSE.txt). The landscape and fictional covers were generated for this project.

The GitHub APK includes *Lofi Relaxing* by VelarioMusic (Pixabay track 598427). The recording has a separate license. The [source build](docs/development.md#audio-assets) includes all six UI sounds and omits the music unless you supply the track.
