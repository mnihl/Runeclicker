# Runeclicker

A runecrafting idle game in the RuneLite sidebar. Click the rune, hire essence
miners and work your way from Air to Wrath. Ascend the Runespan to unlock
permanent perks for your next run.

## Playing

Open the rune icon in RuneLite's sidebar. The game has three tabs.

- **Play** — Click the rune to earn points. Buy talismans to improve clicks and
  buildings to earn points while you play OSRS. Shift-click a building to buy
  up to 10 or Ctrl-click to buy as many as you can afford. Catch golden runes
  for rewards, or take a chance on a dark rune. Each prestige multiplies
  building income by 1.5 and click income by 1.25.
- **Achievements** — Each of the 17 solo achievements adds 1% to all income.
  Party Champion is a separate award that leaves your income unchanged.
- **Party** — Compare lifetime points, rune tiers and ascensions with friends.
  To earn Party Champion, lead a board of at least two players without a tie.

The shop includes an income graph, statistics and a news ticker. The progress
bar estimates the time to your next prestige from your recent income.
See [game mechanics and balance](RUNECLICKER_DESIGN.md) for the details.

## Progress and upgrades from Skedpojkar

Progress saves per character. Income continues while you are logged in, even
with the sidebar closed. There are no offline gains. **Reset progress** asks
for confirmation and keeps your achievements.

Runeclicker uses the same profile keys and save format as Skedpojkar. Open
the same character on the same RuneLite profile to continue your game.
Retired achievements remain in storage and do not count toward the displayed
total or the income bonus.

## Party leaderboard and settings

Everyone should enable Runeclicker and join the same party through RuneLite's
built-in Party plugin using the same passphrase. While logged in and sharing,
your lifetime points, rune tier and ascension count go to party members every
30 seconds and when someone joins. Scores expire after about three minutes
without an update.

The settings control **Short number names**, **News ticker**, **Achievement
notifications** and **Share Runeclicker score**. Turn sharing off to keep your
score private. Achievement notifications appear only in your own chatbox.
Runeclicker never sends game inputs or chat messages to other players.

## Development

Use JDK 11 or later. Run `./gradlew build` (Windows `.\gradlew.bat build`) to
compile against RuneLite and run the test suite. For client testing, use the
VS Code launch configuration or run
[RuneClickerPluginTest](src/test/java/com/skedpojkar/RuneClickerPluginTest.java)
with the JVM option `-ea`. Check login, character switching and plugin restarts
with a saved game. Use two clients to verify party updates and sharing controls.

The Java package remains `com.skedpojkar`. The game rules and versioned save
format live in `clicker/RuneClickerGame`. The sidebar in `panel/MainPanel`
hosts the game, achievements and leaderboard. The `multiplayer` package handles
party scores and ranking. Run `RuneClickerSimulation` in the test sources
to compare progression times before and after balance changes.

[Report a bug or suggest a feature](https://github.com/mnihl/Skedpojkar-plugin/issues).
Include what happened, what you expected and any relevant lines from
`~/.runelite/logs/client.log`. Remove personal details before posting.
