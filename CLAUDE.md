# CLAUDE.md

Orientation for coding agents. For the feature list and architecture breakdown,
read [README.md](README.md); for Runeclicker's mechanics and balance numbers, read
[RUNECLICKER_DESIGN.md](RUNECLICKER_DESIGN.md). This file only captures the
decisions and constraints that aren't discoverable from the code.

## What this is

Runeclicker is a Java sidebar game for RuneLite. It includes a per-character
idle game, achievements and a party leaderboard. The existing Java package
and storage group remain `com.skedpojkar` and `skedpojkar` for compatibility.

## Owner context

- Not deeply experienced in Java or Gradle — explain Java/build concepts, don't assume them.
- Uses **VS Code** with the Extension Pack for Java (not IntelliJ). Note: the VS Code
  Java extension emits compiled `.class` files into `bin/` (gitignored); Gradle uses
  `build/`. Neither is source.

## Design decisions — do not silently undo these

- **Public Hub.** Keep features generic and suitable for the public Plugin Hub.
  Do not target specific players or identify friends in the repository.
- **No input automation, ever.** The plugin displays UI and local achievement
  messages. Its only outbound data is optional score sharing through RuneLite
  parties. Never click, move, send game chat or act on the game.
- **No offline or logged-out progress in Runeclicker.** Income only accrues while
  logged in. The save/load guards in `RuneClickerPanel` (profile-key checks, keeping
  in-memory state on a missing read) exist because an early build wiped progress
  during login; don't simplify them away.
- **Runeclicker saves are versioned.** State is one pipe-delimited string per
  character (`STATE_VERSION` in `RuneClickerGame`). Any new persisted field needs a
  version bump, a default for older saves, and a test loading an old-version
  string, so existing players keep their progress.
- **Keep existing saves accessible.** Preserve the profile keys `runeClicker`,
  `achievements`, `cookieCount` and `runeClickerCorruptBackup`. Keep achievement
  enum names stable. Only solo achievements grant income bonuses.
- **Rules stay out of the UI.** Keep game and ranking rules in
  `clicker/RuneClickerGame` and `multiplayer/ClickerLeaderboard`. Pass time and
  randomness in so the rules can be tested independently.

## Build & test

- `./gradlew build` — compiles against the real RuneLite API and runs the unit
  tests in `src/test`. This is the verify-without-a-client check; use it after
  changes. Add or update tests when changing rules.
- **Balance changes:** run `RuneClickerSimulation` (its `main` prints time per
  prestige tier for a simulated player) before and after touching Runeclicker
  numbers, instead of guessing.
- **Live client testing:** run the `main` method in
  [RuneClickerPluginTest.java](src/test/java/com/skedpojkar/RuneClickerPluginTest.java)
  from VS Code (Run button above `main`, VM option `-ea`), which boots RuneLite
  with the plugin loaded. Anything not confirmed in-game should be treated as
  untested.
- The tests cover rules only. UI, profile switching and party communication are
  not covered and still need the live client.

## Repo notes

- The Gradle wrapper's `distributionSha256Sum` was previously wrong and has been
  corrected to the official Gradle 8.9 checksum; don't "fix" it back.
- Releasing: push here, then open a PR to `runelite/plugin-hub` updating the
  `commit=` hash in `plugins/skedpojkar`.
