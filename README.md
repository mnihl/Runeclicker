# Skedpojkar

**Version 1.0**

Fun sounds and minigames for you and your clanmates: sound/chat announcements
for in-game events, side-panel minigames, and party-based multiplayer
tic-tac-toe.

## Installation

Install RuneLite, open the Configuration sidebar (wrench icon), click
**Plugin Hub** at the top of the plugin list, and search for **Skedpojkar**.

## Features

### Announcements (sounds + chat messages)

Reacts to in-game events with a sound and/or a local chat message (only you
see it). Every trigger has its own toggle in the plugin settings:

| Trigger | Sound file | Default |
|---|---|---|
| You level up | `level_up.wav` | on |
| You die | `own_death_1.wav` / `own_death_2.wav` (random pick) | on |
| Clan broadcast: a member's PvP kill | `clan_kill.wav` | on |
| Clan broadcast: a member died | `clan_death.wav` | on |
| Clan broadcast: a member got a drop | `clan_drop.wav` | on |
| Anyone talks in your clan/friends channel | `clan_chat.wav` | off (noisy) |
| You hit a 0 on another player (30% chance) | `pvp_zero_hit.wav` | on |
| You kill a player (plays 2 s after) | `pvp_kill.wav` | on |
| You complete Floor 5 of the Hallowed Sepulchre | `sepulchre_floor_5.wav` | on |
| You pass the Al Kharid toll gate | `good_job.wav` | on |
| You complete the Corrupted Gauntlet | `good_job.wav` | on |
| You pass the gate having completed Prince Ali Rescue | chat message | on |
| A secret phrase sequence arrives via PMs | `pm_sequence.wav` + chat message | on |
| You enter a house lacking an ornate pool / jewellery box | chat message | on |
| Your opened bank is worth under a threshold (default 1M) | chat message, once per session | on |
| A new item is added to your collection log | `collection_log.wav` | on |
| You complete a quest | `quest_complete.wav` | on |
| You complete a combat achievement task | `combat_task.wav` | on |
| You get a pet | `pet_drop.wav` + chat message | on |

Level-up and your own death also print a chat message; the other sound
triggers are sound-only.
Clan triggers match the *type* of broadcast, never specific player names.
Global settings: chat messages on/off, sounds on/off, volume (default 25).
The collection log trigger needs the game's own collection log chat
notification turned on (in-game settings). The Info tab has a sound picker
with a Play button to hear any sound at your current volume.

**Custom sounds:** every sound above is bundled and works out of the box. To
replace one, drop a `.wav` file with that name into `~/.runelite/skedpojkar-sounds/` (Windows:
`C:\Users\<you>\.runelite\skedpojkar-sounds\`). Your files always take
precedence over the bundled ones. Files must be uncompressed PCM `.wav` — a
renamed `.mp3` will not play. The folder and a `README.txt` listing the file
names are created automatically on first start.

### Side-panel minigames

A sidebar button (orange spoon) opens a panel with tabs:

- **Info** — what everything does, in-panel.
- **Clicker** — runecrafting idle clicker: click the rune to craft (with crits
  and catchable golden runes), buy RS-flavored buildings and upgrades
  (pouches, essence miners and their pickaxes, ZMI trips...), and prestige
  through the real rune tiers Air → Wrath, each boosting your buildings ×1.5
  and your clicks ×1.25. A first ascension takes roughly a day of logged-in
  play. Beyond Wrath, Ascend the Runespan to spend points on permanent perks.
  Dark runes are a gamble, and each Runeclicker achievement adds 1% income.
  A glow in the rune's colour, floating numbers, a progress bar to the next
  prestige, an income graph and a news ticker of rune headlines dress it up. Progress saves
  per character; no offline gains (it only runs while you're logged in). See
  [RUNECLICKER_DESIGN.md](RUNECLICKER_DESIGN.md).
- **TTT** — tic-tac-toe against a simple AI (win > block > center > random)
- **Facts** — random facts from a built-in pool
- **Party** — multiplayer tic-tac-toe and a Runeclicker leaderboard (see below)
- **Ach.** — every achievement in the plugin (Runeclicker, in-game and
  side-panel ones), with what you've unlocked on this character and progress
  on counted ones (e.g. "Toll dodger (3/10)"). Secret ones stay hidden until
  earned.

### Party tic-tac-toe

Play tic-tac-toe with a friend through the game client: both players install
this plugin and join the same party via RuneLite's built-in **Party plugin**
(same passphrase). Whoever moves first is X, the next member to move is O,
turns alternate, and wins/draws are detected. Anyone else in the party watches
the game. Someone who joins mid-game is sent the current board, and the game
ends if one of its two players leaves. All party members need this version
of the plugin or newer. Moves are relayed over RuneLite's official party websocket; a short delay
before your own move appears is normal.

### Party Runeclicker leaderboard

The Party tab also ranks everyone in your party by Runeclicker lifetime
points, with their rune tier. While you're logged in, your score is sent to
the party every 30 seconds (and straight away to anyone who joins). Someone
who logs out, leaves, or turns sharing off drops off the board after about 3
minutes. Topping a board of two or more earns an achievement. Turn sharing off
with **Share Runeclicker score** in the plugin settings (Party section).

## Bugs & feature requests

Found a bug or want a feature? Open an issue on
[GitHub](https://github.com/mnihl/Skedpojkar-plugin/issues). For bug reports,
please include what happened, what you expected, and — if the client was open —
the relevant lines from `~/.runelite/logs/client.log` (the plugin logs under
`com.skedpojkar`). Issues are public: leave out your character name, and check
pasted log lines for anything personal (such as your user name in a file
path). For Runeclicker problems, say whether you switch between characters
and whether you play on multiple computers.

## Privacy & rules

This plugin only reads game events, plays local sounds, prints local-only chat
messages, and draws UI. It performs no input automation and never acts on the
game. No triggers key on specific player names — clan announcements react to
broadcast types only, in channels you are a member of. The only thing it
sends anywhere is party data, and only while you're in a RuneLite party:
tic-tac-toe moves and (unless turned off) your Runeclicker score, which only
your party members receive.

---

## Development

Prerequisites: JDK 11+ and an IDE with Java support (developed with VS Code +
Extension Pack for Java; IntelliJ works too).

Run [SkedpojkarPluginTest.java](src/test/java/com/skedpojkar/SkedpojkarPluginTest.java)'s
`main` method (VM option `-ea` required) to boot a RuneLite client with the
plugin loaded. `./gradlew build` compiles and runs the unit tests without
launching. The tests cover the rules (Runeclicker maths and saves, tic-tac-toe and party
games, the party leaderboard, chat matching, the toll gate and house checks,
the facts file and the achievement list), not the UI. GitHub
Actions runs the same build on every push and pull request. To see how long each Runeclicker tier takes for a
simulated player, run the `main` method of
[RuneClickerSimulation.java](src/test/java/com/skedpojkar/clicker/RuneClickerSimulation.java).
Logs are in `~/.runelite/logs/client.log`, under `com.skedpojkar`.

### Known gaps / not yet verified in-game

- Sepulchre floor 5 and Corrupted Gauntlet triggers — message matching is in
  place (both `GAMEMESSAGE` and `SPAM` types), wordings confirmed, but a live
  firing hasn't been observed
- Collection log, quest and combat task triggers — wordings match what other
  Plugin Hub plugins use, but a live firing hasn't been observed here
- Pet trigger — wordings are from the OSRS wiki's Pet page, not yet seen live
- Party leaderboard and party tic-tac-toe seats/sync — need two or three
  clients in one party to confirm
- Clan broadcast phrases are best-guess — verify against real broadcasts
- Bank value uses GE prices, so untradeables count as 0
- Runeclicker's look (glow, floating numbers, golden and dark runes on the
  stage, progress bar, building icons, income graph, news ticker, the rolling
  points counter) has only been rendered outside
  the client, with stand-in sprites; check it with real item sprites, the
  RuneLite theme and a scrollbar showing

### Architecture

```
src/main/java/com/skedpojkar/
├── SkedpojkarPlugin.java         # Entry point: wires everything up in startUp()/shutDown()
├── SkedpojkarConfig.java         # Settings panel definition (each method = one setting)
├── announce/
│   ├── AnnouncementTriggers.java # @Subscribe event handlers → chat/sound
│   ├── ClanBroadcast.java        # Classifies clan broadcasts by wording
│   ├── GameMessage.java          # Classifies game messages (completions, collection log, pets)
│   ├── HouseScan.java            # Is this a player-owned house, and is it lacking?
│   ├── PmSequence.java           # Secret PM sequence progress
│   └── TollGate.java             # Al Kharid toll gate crossing check
├── clicker/
│   ├── RuneClickerGame.java      # Runeclicker rules, numbers and save format (no UI)
│   ├── NumberText.java           # Runeclicker's numbers as text: full digits, short names, durations
│   ├── RateMeter.java            # Income over the last minute, for the time-to-prestige guess
│   ├── RollingCounter.java       # The points total rolling smoothly up
│   ├── IncomeHistory.java        # The last hour's income, for the graph
│   └── NewsLines.java            # Reads the news ticker's headlines
├── achievements/
│   ├── Achievement.java          # Enum of all achievements (ids, groups, descriptions)
│   └── AchievementManager.java   # Plugin-wide unlock/count tracking, per character
├── sound/
│   ├── Sound.java                # Enum of sounds → expected .wav file names
│   └── SoundEngine.java          # Bundled + user sounds, playback via AudioPlayer
├── multiplayer/
│   ├── ClickerLeaderboard.java   # Party leaderboard ranking rules
│   ├── PartyClickerScore.java    # The score message relayed between party members
│   ├── PartyGame.java            # Party game rules: board, seats, late-joiner sync
│   ├── PartyGameMessage.java     # The message relayed between party members
│   ├── PartyLeaderboard.java     # Party send/receive, feeds ClickerLeaderboard
│   ├── PartyTicTacToe.java       # Party send/receive, feeds PartyGame
│   └── TicTacToeRules.java       # Win/draw/turn rules, shared with the solo tab
└── panel/
    ├── SkedpojkarPanel.java      # The sidebar panel (tab container)
    ├── *Panel.java               # One class per tab, plain Java Swing
    ├── RuneButton.java           # Runeclicker's animated rune
    ├── RuneStage.java            # The rune's stage: glow, floating numbers, embers, prestige flash
    ├── GoldenRune.java           # The catchable golden (or dark) rune
    ├── PrestigeBar.java          # Progress bar to the next prestige
    ├── IncomeGraph.java          # Last hour's income as a small graph
    ├── BuildingStrip.java        # Owned buildings as icons with counts
    └── NewsTicker.java           # Runeclicker's news headlines

src/main/resources/com/skedpojkar/
├── facts.txt                     # The Facts tab's pool, one fact per line
├── clicker_news.txt              # Runeclicker headlines; "tier|" holds one back until that rune
└── sound/*.wav                   # Bundled sounds (mono, 22.05 kHz, 16-bit PCM)
```

### Recipes for common extensions

**Add a new announcement trigger:** add an `@Subscribe` method to
`AnnouncementTriggers` for any [RuneLite event](https://static.runelite.net/api/runelite-api/net/runelite/api/events/package-summary.html),
call `announce(...)` and/or `soundEngine.play(...)`, and add a toggle to the
config interface. Quest completions / collection log slots are detected by
regex on chat messages — see [c-engineer-completed](https://github.com/m0bilebtw/c-engineer-completed)
for ready-made patterns. Player-name-targeted triggers are not allowed
(see [Rejected features](https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features)).

**Add a new sound:** add one line to the `Sound` enum; bundle a default `.wav`
in `src/main/resources/com/skedpojkar/sound/` if it should ship with one. The
sounds-folder README updates itself on next startup.

**Add a new minigame tab:** create a `JPanel` subclass in `panel/` and add one
`tabs.addTab(...)` line in `SkedpojkarPanel`. Persist state via `ConfigManager`
like `RuneClickerPanel` does. Only touch Swing from the Swing thread — if
reacting to game/party events, wrap UI updates in `SwingUtilities.invokeLater`
(see `PartyTicTacToe.notifyBoardChanged`).

**Improve party tic-tac-toe:** remaining idea — a challenge/accept handshake
instead of an always-open board. The rules live in `PartyGame` (tested in
`PartyGameTest`). New message types: extend `PartyMemberMessage`, register in the plugin's
`startUp()` with `wsClient.registerMessage(...)`, receive via an
`@Subscribe on<ClassName>` method.

**Change the icon:** the spoon is `icon.svg` at the repo root; regenerate the
PNGs from it (16x16 to `src/main/resources/com/skedpojkar/icon.png` for the
sidebar, 48x48 root-level `icon.png` for the Plugin Hub listing).

**Grow the facts pool:** add a line to
`src/main/resources/com/skedpojkar/facts.txt` (one fact per line, `#` for
comments). `FactsTest` checks the file loads and no fact is too long.

**Add an achievement:** add an entry to the `Achievement` enum with its group;
give it a count (last argument) if it should take several occurrences, and
mention that number in its description. Call `achievements.unlock(...)` or
`achievements.count(...)` where it happens. The Ach. tab picks it up.

### Releasing an update

Push to this repo, then open a PR to
[runelite/plugin-hub](https://github.com/runelite/plugin-hub) updating the
`commit=` hash in `plugins/skedpojkar` to the new commit.
