# Contributing to ReDeck

[Build and test](docs/development.md) · [Architecture](docs/architecture.md) · [Security](SECURITY.md)

ReDeck focuses on browsing and launching standalone Android games on handhelds. Helpful contributions include fixes for controller navigation, missed games, artwork loading, accessibility and returning from a game. Discuss broader features in an issue before implementing them.

## Report a bug

Search existing issues first. If you find the same problem, add your device details and reproduction steps. Otherwise, open a bug report with the following information.

- ReDeck version or commit, handheld model and Android version
- Controller layout, confirm button and input method
- Theme, starting shelf, exact button sequence, expected result and actual result
- Previous version for update issues, or UI and music settings for sound issues
- Whether it happens every time, after a fresh launch or only after returning from a game

For example, “On Favorites with two games, I press X to remove the first. The second tile gains focus, but A launches the removed game.” Include a short recording if it helps explain the timing. Remove private details and use [the security process](SECURITY.md) for sensitive reports.

## Make a change

1. Follow the [setup instructions](docs/development.md#set-up-the-tools) and verify the current build before editing.
2. Create a branch from the latest `main`. If you lack write access, use a fork when available.
3. Keep the change focused. Update the [player guide](docs/playing.md) if a control or menu changes.
4. Add a regression test that reproduces a bug or exercises the new behavior. Use JVM tests for library rules and Android tests for Compose, input and storage.
5. Run the [local checks and device tests](docs/development.md#run-the-tests). Report skipped checks and their reason.

Keep the core library usable offline and accessible by controller. For schema changes, include the exported Room schema, a migration and a test that preserves existing entries. Use original or appropriately licensed artwork and include any required attribution.

## Open a pull request

Describe the player-visible effect, the approach and how you tested it. For visual changes, use the [screenshot fixture](docs/development.md#capture-the-guide-screenshots) to show the affected theme or menu with fictional games. For controller changes, include the button sequence and whether you used a physical device or emulator.

Leave build output, device logs, local SDK paths and signing material out of the commit. Review the diff for private information before pushing. Contributions to the source follow the [Apache 2.0 license](LICENSE).
