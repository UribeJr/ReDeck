# How ReDeck builds a shelf

[ReDeck](../README.md) · [Discovery](#discovery-and-identity) · [Storage](#local-state) · [Input](#selection-and-launch) · [Rendering](#artwork-and-rendering)

The Android app uses one activity, a Kotlin view model and Jetpack Compose. Android supplies the installed packages. ReDeck stores your choices separately so a rescan can update the library without losing edits.

```mermaid
flowchart TD
    Android["Android PackageManager"] --> Installed["Launchable apps"]
    Installed --> Merge["Reconcile by package name"]
    Room["Room customizations"] --> Merge
    Merge --> Library["Library state"]
    Preferences["DataStore settings"] --> Library
    Library --> Shelf["Compose shelf"]
    Input["Controller or touch"] --> Shelf
    Shelf -->|Play| Intent["Android launch intent"]
    Intent -->|Launch accepted| Room
    Shelf -->|Favorite or edit| Room
    Shelf -->|Change preferences| Preferences
```

## Discovery and identity

[MainActivity](../app/src/main/java/org/redeck/MainActivity.kt) requests a scan on resume and when packages change while the activity is started. [DeckModel](../app/src/main/java/org/redeck/DeckModel.kt) cancels a superseded scan and runs package queries off the main thread.

[Library.kt](../app/src/main/java/org/redeck/Library.kt) queries activities with `ACTION_MAIN` and `CATEGORY_LAUNCHER`. It excludes ReDeck, collapses multiple activities into one entry per package and skips packages removed during the scan.

The package name is the stable key. A custom title changes the label and title sort order. It never changes which app launches.

| Saved inclusion | Shelf behavior |
| --- | --- |
| No override | Include games identified by Android's category or legacy game flag. |
| True | Include the launchable package even when Android doesn't classify it as a game. |
| False | Hide the package from all three shelves. |

Removing a package removes it from the scan. Its saved row stays in Room and applies again if the same package name returns.

## Local state

| Store | Contents |
| --- | --- |
| Room, `library.db` | One customization per edited or played package. Stores visibility, title, favorite, last launch time and artwork paths. |
| Preferences DataStore, `settings` | Initial shelf, theme, sorting, button mapping, animation setting, audio switches, volume levels and last launched package. |
| Private files | Imported images in the app's files directory. |
| Compose saved state | Selected package, fallback position, shelf, open panel, cursor and rename draft. |

The view model combines scan results, Room rows and preferences into a `StateFlow`. The UI observes that state while active. Database updates read and modify the current record in a transaction so one field change preserves the others. The [versioned schema](../app/schemas/org.redeck.LibraryDb/1.json) is part of the repository.

## Selection and launch

[Controls](../app/src/main/java/org/redeck/Controls.kt) translates Android key events and joystick motion into navigation actions. The stick uses the dominant axis, a 0.52 threshold, a 340 ms initial delay and a 105 ms repeat interval. ReDeck stops repeat on pause, focus loss and launch.

[Deck](../app/src/main/java/org/redeck/Deck.kt) handles both touch and controller actions. It reads the current selection when an action arrives. This matters if a direction change and confirm arrive before the next frame. The shelf tracks the selected package and falls back to a nearby position if it disappears.

On **Play**, ReDeck asks Android for the package's launch intent. After Android accepts the launch, ReDeck records the time and package. A missing activity or denied launch triggers a notice and a rescan. A game can still fail inside its own process after launch. Recently played records the handoff, not time spent playing.

## Artwork and rendering

The system picker returns an image URI. ReDeck copies the image into private storage, checks the byte count and pixel dimensions, then tries a sampled decode. It updates the database before removing the previous file. Canceling the picker preserves the current image.

[Home](../app/src/main/java/org/redeck/Home.kt) lays out Graphite, Retro and Solo. The theme reader maps the old `Porcelain` preference to `Retro`. [Retro](../app/src/main/java/org/redeck/Retro.kt) draws the cartridge shell separately from the cover so selection changes only the shell color. [Cartridge](../app/src/main/java/org/redeck/Cartridge.kt) shares a lazy row and uses Coil for custom artwork. [Visuals](../app/src/main/java/org/redeck/Visuals.kt) samples icon colors for the fallback backdrop and caches up to 48 icons. The layout uses a 768 × 432 design reference scaled to the available space.
