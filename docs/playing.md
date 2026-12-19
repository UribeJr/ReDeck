# Set up your game library

[ReDeck](../README.md) · [Find games](#find-games) · [Controls](#controls) · [Audio](#sound-and-music) · [Artwork](#artwork) · [Troubleshooting](#troubleshooting)

Start with ReDeck and at least one game installed in the same Android profile. See [Build and install](development.md) if you need an APK.

## Find games

Open ReDeck. It shows launchable apps that Android identifies as games. Some native ports ship without a game category. You can add those yourself.

![The first-run screen with a Manage library button](welcome.png)

1. Choose **Manage library** on the empty screen or press **Start → Manage library**.
2. Find the app under its original Android name. Use **L1** and **R1** to jump six rows at a time.
3. Press **A** on **+ Add**. The row changes to **Added**. Press **B** to return.
4. Select **All games**, highlight the game and press **A**. To return, exit the game or choose ReDeck in Android Recents.

To hide an entry, press **Y → Hide from library**. Add it back through **Manage library**. Hiding keeps the game installed and preserves your changes.

## Controls

These are the defaults. Button hints at the bottom of the screen respond to touch.

| Where | Input | Result |
| --- | --- | --- |
| Shelf | Left / right | Move one game, or hold to repeat |
| Shelf | A | Launch the highlighted game |
| Shelf | X | Toggle favorite status |
| Shelf | Y | Open game options |
| Shelf | L1 / R1 | Cycle through the three shelves |
| Shelf | Start | Open settings |
| Favorites or Recently played | B | Return to All games |
| All games | B | Send ReDeck to the background |
| Menu | Up / down, then A | Select a row and apply it |
| Menu | B | Go back |
| Rename keyboard | X / Start | Delete one character / save |

For touch input, swipe the shelf, tap a tile, then tap **Play**. Tap a shelf name to switch views. Tap **Menu** to change settings.

## Choose a theme

Press **Start**, move down to **Theme** and press **A** to cycle through the three layouts. Press **B** to return. On a touchscreen, tap **Menu** and then the **Theme** row. The choice saves automatically.

**Graphite** is the default. The selected cartridge rises above the row with a mint outline. This theme shows custom backgrounds.

![Graphite with six cartridges and landscape artwork](library.png)

**Retro** raises the selected cartridge in cobalt blue against a cream shelf. An orange heart marks favorites and a gold button marks the primary action. If you used Porcelain, the update selects Retro for you.

![Retro with Cloudbound lifted above the shelf](retro.png)

**Solo** shows a single large cartridge next to a strip of thumbnails. A mint frame follows your selection in the strip.

![Solo with a large cartridge beside the title and browsing strip](solo.png)

All three themes use the same games, favorites, logos and cover art. Switching themes keeps your custom backgrounds saved.

## Organize games

- **Start → Default view** sets the shelf for a fresh start. The default is **All games**.
- **Start → Sort games** cycles through **Title A–Z**, **Last played** and **Newest first**. Newest first uses the Android installation date.
- **Recently played** always lists the latest launches first. Only launches through ReDeck count. Launching the same game again moves it to the front.
- **Y → Rename game** changes the shelf title. Use **Clear** to replace the entire title, **Case** to switch letter case and **Start** to save. Choose **Restore original name** to undo the change.
- **Start → Animations** toggles selection and backdrop transitions.

## Sound and music

Press **Start → Audio**. Select **UI sounds** or **Background music** to turn it on or off. The two switches work independently. Select the corresponding volume row to cycle through Low, Medium and High. ReDeck remembers each setting. Your device's media volume controls the overall output.

The defaults are Medium for effects and Low for music. Listen for a soft tap between games, a lower single tap when you change shelves and a two-note chime when you favorite a game. Holding a direction at the edge of a list stays silent.

When the build includes music, it loops while you browse. It pauses when you launch a game or leave ReDeck. If another app is playing music, ReDeck lets it continue. To start the soundtrack manually, turn **Background music** off and back on. Builds without the optional track show only the UI sound controls.

## Artwork

Select a game, press **Y → Artwork**, choose a slot, then select a local image in Android's file picker. ReDeck saves a private copy. You can choose **Replace** or remove each image separately.

| Slot | Suggested dimensions | How it appears |
| --- | --- | --- |
| Background | 1920 × 1080 | Fills the screen in Graphite. Keep the focal point toward the right so the game title stays readable. |
| Shelf artwork | 600 × 600 | Fills the cartridge label and Solo thumbnail. |
| Game logo | 800 × 400 | Replaces the text title. A transparent PNG works well. |

Use a supported image up to 32 MiB and 16,384 pixels per side. A game without custom art uses its app icon and title. Graphite also tints the default landscape.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| A game is missing | Switch to **All games**, then look in **Manage library**. Check that Android can launch the app in this profile. |
| The app only appears under its old name | **Manage library** uses Android's label even after you rename a game in ReDeck. |
| A and B feel reversed | Open **Start → Confirm button** and select the other button. The hints update with your choice. |
| A game won't open | Launch it directly from Android. Return to ReDeck to refresh the list. |
| An image won't import | Try a smaller JPEG or PNG saved on the device. Confirm there is space for the copy. |
| Removing a favorite makes it disappear | The Favorites shelf only displays marked games. Press **B** to find it again. |

See [Privacy and storage](privacy.md) before clearing app data. If a problem persists, [report it with reproduction steps](../CONTRIBUTING.md#report-a-bug).
