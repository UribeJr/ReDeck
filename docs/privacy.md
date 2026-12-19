# Privacy and local storage

[ReDeck](../README.md) · [Player guide](playing.md) · [Security reports](../SECURITY.md)

ReDeck runs on your device. It requires no account, includes no analytics service and requests no internet permission.

## What ReDeck reads

- **Launchable apps.** ReDeck asks Android for apps with a launcher entry. It reads package names, labels, icons, game classification and install and update times. This lets you include ports that Android doesn't flag as games.
- **Images you choose.** Android's document picker gives ReDeck access to the selected image. ReDeck copies it into private storage. A file provider you choose may use its own network connection.
- **Device state.** ReDeck reads the clock and battery level for the top bar.

The [manifest](../app/src/main/AndroidManifest.xml) declares a launcher query. ReDeck doesn't request broad package visibility, access to your photo library or Android usage statistics.

## What stays on the device

ReDeck saves changes to your library, preferences and imported images. It stores music and effect levels locally. Playback uses bundled files and requires no microphone access. It records the most recent launch time per game launched through ReDeck. It doesn't monitor gameplay or read save files. Games you open run independently and have their own permissions.

| Action | Result |
| --- | --- |
| Update ReDeck from a previous GitHub alpha | Keeps game names, artwork, favorites and preferences. A saved Porcelain selection opens in Retro. |
| Hide a game | Removes its tile from all shelves. ReDeck retains the entry, including favorites and artwork. |
| Remove or replace artwork | Removes the old private copy. Your original file stays where you put it. |
| Uninstall a game | Removes it from the visible library. A later install under the same package name can reuse the saved settings. |
| Clear ReDeck storage or uninstall ReDeck | Deletes ReDeck's local data, including imported images. Your games and their own data remain installed. |

ReDeck disables Android backup and requests exclusion from [cloud backup and device transfer](../app/src/main/res/xml/local_only.xml). Keep the original artwork if you want to use it on another handheld. There is no account-based recovery or library sync.

## Sharing a bug report

Screenshots and logs can reveal your installed apps, account names or file paths. Crop screenshots and remove personal details before sharing them. See [Contributing](../CONTRIBUTING.md#report-a-bug).
