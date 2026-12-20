# Set up your game library

[Install or update ReDeck](../README.md#install-or-update) · [Controls](#controls) · [Themes](#choose-a-theme) · [Sorting](#organize-games) · [Names](#rename-a-game) · [Artwork](#artwork) · [Audio](#sound-and-music) · [Troubleshooting](#troubleshooting)

This guide covers ReDeck **v0.4.0-alpha**. The screenshots use fictional games on an Android 13 emulator. You can follow along with any launchable game in the same Android profile as ReDeck.

## Find games

Open ReDeck. Android identifies most games automatically. If no games appear, the first screen offers **Manage library**.

![An empty Graphite shelf with Manage library in the bottom left](welcome.png)

1. Choose **Manage library** on the empty shelf or press **Start → Manage library**.
2. Find the app under its original Android name. Use **L1** and **R1** to jump six rows at a time.
3. Press **A** on **+ Add**. The row changes to **Added**. Press **B** to return.
4. In **All games**, highlight the game and press **A**. To return, exit the game or choose ReDeck in Android Recents.

To hide an entry, press **Y → Hide from library**. Add it back through **Manage library**. Hiding keeps the game installed and preserves your changes.

## Controls

These are the defaults. To swap **A** and **B**, open **Start → Controls → Confirm button**. Follow the updated hints at the bottom of the screen.

| Where | Input | Result |
| --- | --- | --- |
| Shelf | D-pad or left stick, left / right | Move one game, or hold to repeat |
| Shelf | A | Launch the highlighted game |
| Shelf | X | Toggle favorite status |
| Shelf | Y | Open game options |
| Shelf | L1 / R1 | Cycle through All games, Favorites and Recently played |
| Shelf | Start | Open settings |
| Favorites or Recently played | B | Return to All games |
| All games | B | Send ReDeck to the background |
| Menu | Up / down, then A | Select a row and apply it |
| Menu | B | Go back |
| Rename keyboard | X / Start | Delete one character / save |

On a touchscreen, swipe the shelf, tap a cover, then tap **Play**. Tap a shelf name to switch views. Tap **Options** to edit the selected game or **Menu** to change settings.

## Choose a theme

Press **Start → Appearance → Theme** and choose a theme with the D-pad and **A**. **B** returns one level; **Start** closes settings. On a touchscreen, use **Menu → Appearance → Theme**. ReDeck saves the choice and keeps the same game selected.


### Graphite

New installations start in Graphite. A mint outline follows the raised cartridge. Choose this layout to see your [custom backgrounds](#artwork) behind the shelf.

![Graphite shows the selected game above a row of six cartridges against a landscape](library.png)

### Retro

A cobalt cartridge lifts above the cream shelf. An orange heart marks favorites, and a gold button marks the primary action. If you used Porcelain, the update selects Retro automatically.

![Retro with Cloudbound raised above the other cartridges and a blue line under the selection](retro.png)

### Solo

One large cartridge sits beside the title. A mint frame follows the selection through the thumbnail strip.

![Solo with Cloudbound enlarged beside a row of six thumbnails](solo.png)

### Prism

The square cover lights the screen around it. Move left or right to see that color change; without usable cover art, Prism has a cool blue fallback. Press **A** as usual.

![Prism lights the shelf using Cloudbound’s square cover](prism.png)

### Relay

Press **A** to see the case slide into the dock just before the game opens. With animations off, Relay opens the game immediately.

![Relay angles the square game case above its slot](relay.png)

### Pulse

Choose **Start → Appearance → Preview Pulse** to try the stage immediately. Turn on **Pulse on external display** to let it appear after 45 seconds with no input on the shelf while an external presentation display is connected. It’s off by default. The first button or tap wakes ReDeck without launching a game or moving the shelf selection. Pulse is static with animations off and does not override Android’s sleep timer.

![Pulse shows three game covers on its stage](pulse.png)

All five themes and Pulse reuse your square covers and saved crops. Custom backgrounds stay saved and are shown in Graphite.

## Organize games

- **Start → Controls → Default view** sets the shelf for a fresh start. The default is **All games**.
- **Start → Controls → Sort games** cycles through **Title A–Z**, **Last played** and **Newest first**. Newest first uses the Android installation date.
- **Recently played** always lists the latest launches first. Only launches through ReDeck count.
- **Start → Appearance → Animations** toggles selection and backdrop transitions.

## Rename a game

1. Highlight the game and press **Y → Rename game**.
2. Choose **Clear** to start over, or press **X** to delete one character. Move to a letter and press **A** to type it. **Case** switches between uppercase and lowercase.
3. Press **Start** or select **Save**. Press **B** to return to the shelf. With **Title A–Z** sorting, the game may move to a new position.

![Rename game keyboard with Clear, Case and Save below the letters](rename.png)

To undo a saved rename, choose **Y → Restore original name**. Android and **Manage library** always show the original app label. A custom game logo takes the place of the title on the shelf.

## Artwork

Select a game and press **Y → Artwork**. Choose a slot and select an image in Android's file picker. ReDeck saves a private copy on your device.

![Artwork for Cloudbound with an existing shelf cover and empty background and logo slots](artwork.png)

| Slot | Suggested dimensions | How it appears |
| --- | --- | --- |
| Background | 1920 × 1080 | Fills Graphite. Keep the focal point toward the right so the title stays readable. |
| Shelf artwork | 600 × 600 | Fills the square cartridge label and Solo thumbnail. |
| Game logo | 800 × 400 | Replaces the text title. A transparent PNG works well. |

Use an image up to 32 MiB and 16,384 pixels per side. Choose **Replace** to pick another file or **Remove** for the slot you want to clear. The original file stays on your device. Without a cover or logo, ReDeck shows the app icon or game title.

## Cartridge Workshop

Choose **Y → Cartridge Workshop** to style the selected game. Cycle shell colors, fit the whole cover or choose a tighter center crop, and preview it before selecting **Save look**. **Back** discards the draft. For a game without a cover, its Android icon stays visible inside the chosen shell.

**Export look** saves the current color and crop plus a resized copy of the shelf cover (if present) as a ReDeck JSON file. It does not include games, saves, personal notes, backgrounds, logos, or image metadata. **Import look** loads a preview for the game you selected; it does not apply changes until you save. A look without a cover leaves the existing cover in place. Workshop covers accept PNG, JPEG and WebP up to 6 MiB; original artwork outside the Workshop is unchanged.

## Port Cards

Highlight any installed game and press **Y → Port Card**. The card shows the build Android reports, or **Not reported** if none is available. Add an HTTPS project link and use **My notes** for details such as what works docked or what you needed to set up. Notes are private to this device. Clear a field and save to remove your entry.

A bundled project reference is labeled with its checked date. It is not a live update check or a claim that your copy came from the linked project. Release links open in your browser only when you select them. ReDeck does not download or install updates. Press **B** to return through game options to the same cartridge.

## Sound and music

Open **Start → Audio**. Move down past **Animations** if Audio is below the visible rows. Select **UI sounds** or **Background music** to toggle it. Each volume row cycles through Low, Medium and High.

![Audio menu in the GitHub build with UI sounds at Medium and background music at Low](audio.png)

To hear just the controller cues, turn **Background music** off and leave **UI sounds** on. ReDeck remembers both switches and volume levels. Your handheld's media volume controls the overall output.

[Listen to the four-second WAV preview](https://raw.githubusercontent.com/UribeJr/ReDeck/main/docs/ui-sounds.wav). The six cues play in this order.

| Cue | When you hear it |
| --- | --- |
| Move | The selection changes between games or menu rows. |
| Shelf change | You switch views with L1, R1 or a tap. |
| Confirm | You open a menu or apply a choice. |
| Back | You go back or remove a favorite. |
| Favorite | You mark a game with X. |
| Launch | You choose Play. |

The GitHub APK loops *Lofi Relaxing* by VelarioMusic while you browse. Music pauses when you launch a game or leave ReDeck. If another app is already playing music, ReDeck lets it continue. To request playback, toggle **Background music** off and back on.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Android reports an update conflict | Keep ReDeck installed. Check the [signing and upgrade instructions](../README.md#install-or-update). |
| A game is missing | Switch to **All games**, then check **Manage library**. Confirm Android can launch the app in this profile. |
| A new background is missing | Choose **Graphite** in **Start → Theme**. |
| A new name is missing | Check for a custom game logo. **Manage library** always uses the Android name. |
| The music controls are missing | A [source build](development.md#audio-assets) without the track shows only UI sound controls. |
| A game won't open | Launch it directly from Android. Return to ReDeck to refresh the list. |
| An image won't import | Try a smaller JPEG or PNG. Confirm there is space for the private copy. |
| Removing a favorite makes it disappear | The Favorites shelf only displays marked games. Press **B** to find it again. |

See [Privacy and storage](privacy.md) before clearing app data. If a problem persists, [report it with reproduction steps](../CONTRIBUTING.md#report-a-bug).
