# Changelog

[Download the current alpha](https://github.com/UribeJr/ReDeck/releases/tag/v0.4.0-alpha) · [Install or update](README.md#install-or-update) · [Player guide](docs/playing.md)

## 0.4.0 — Prism, Relay, and Pulse

- Prism lights the shelf from your existing game cover; Relay gives Play a short case-insertion animation.
- Preview Pulse on any screen, or opt in to an idle stage on a connected external display. The first input wakes without launching a game.
- Settings now group Appearance, Controls and Audio, with a dedicated theme picker.
- Existing game art, crops, names, notes and preferences do not need to be set up again.

## 0.3.0 — Cartridge Workshop and Port Cards

- Preview shell colors and cover crops for any installed game. Save and import portable cartridge looks with optional cover art.
- See the installed build, store a project link and keep private setup notes in Port Cards. Bundled references are dated, not an update service.
- One-button Play and offline operation are unchanged. Existing library customizations migrate in place.

## 0.2.1 — Retro and softer sounds

- Porcelain becomes [Retro](docs/playing.md#retro). A cobalt cartridge follows your selection on a cream shelf with navy, orange and gold accents.
- Hear [six softer cues](docs/playing.md#sound-and-music) as you browse, change shelves, confirm, go back, mark favorites and launch games.
- Update in place to keep your library, artwork and preferences. A saved Porcelain selection opens in Retro automatically.

The Android 13 upgrade check preserved a custom name, favorite, cover, background and audio settings from 0.2.0. [Repeat the check](docs/development.md#test-an-in-place-update).

## 0.2.0 — Cartridge themes

- Choose Graphite, Porcelain or Solo under **Start → Theme**. The selection saves locally.
- Browse raised cartridges against a landscape, larger labels on a light shelf or a single enlarged cover beside a thumbnail strip.
- Keep the current game selected while switching layouts. App icons fill in for missing covers.
- Give the shelf focus at startup so the first D-pad press moves the selection.

## 0.1.1 — Audio update

- Hear distinct cues for navigation, shelf changes, confirmation, back, favorites and launching.
- Change UI sound and music volume independently under **Start → Audio**. Each has a separate mute switch.
- Listen to *Lofi Relaxing* by VelarioMusic in the music-enabled build. Playback pauses outside ReDeck and resumes when you return.
- Keep preferences intact when changing multiple settings in quick succession.

## 0.1.0 — Initial development build, December 18, 2026

### Library and launch

- Browse installed Android games on a landscape shelf and launch the selection with one press.
- Add ports manually, hide games, rename entries and switch between All games, Favorites and Recently played.
- Return to the selected title after leaving a game. Refresh the library when installed apps change.

### Controls and presentation

- Navigate by D-pad, analog stick or touch. Swap A and B, change the default shelf and sort order, or turn off animations.
- Import a local background, tile and logo for each game. Use the app icon and tinted landscape when custom art is absent.
- Save library preferences and customizations locally without an account.

### Verification

The first build passed three JVM tests and six Android tests. The Android 13 emulator also verified detection, launch, return and removal with a test package. Physical Retroid Pocket 4 Pro input and frame timing remain unverified.

See the [build guide](docs/development.md) for installation and test instructions.
