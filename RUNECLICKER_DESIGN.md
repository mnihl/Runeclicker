# Runeclicker — design & mechanics (v1.0)

Cookie-clicker, RS-modified: click a rune to craft, spend points on upgrades
that craft for you, and prestige up the rune tiers. Replaces the old cookie
clicker (existing cookie counts migrate into starting points, once, per
character). All numbers live as constants at the top of
`clicker/RuneClickerGame` (the rules, with no UI; `RuneClickerPanel` only draws
it) and are meant to be tuned. Run `RuneClickerSimulation` in `src/test` to see
the time per tier a change produces.

## Core loop

- The button is your current rune (real item sprite). Clicking crafts points;
  each click has a 5% chance to **crit** for ×10.
- Points buy **shop upgrades**: the talisman adds to points/click; the rest
  generate points/second (idle). Idle only accrues while logged in.
- At the **prestige cost** you reset points and upgrades, advance to the next
  rune, and permanently multiply building income by 1.5 and click income by
  1.25.
- **Golden runes** appear every 3–10 min for 10 s; catch one for a points
  jackpot or a ×7 income frenzy (30 s), 50/50.
- One appearance in five is a **dark rune** instead, a gamble: 45% a jackpot
  twice a golden one, 15% a ×15 wrath frenzy for 15 s, 40% all income halved
  for 30 s. Leaving it alone is safe. Dark runes don't count towards the
  golden-rune achievements.

## Income

`pointsPerClick = (1 + talismans) × 2^pouches × 1.25^tier × boosts` (+ Practised hands)
`pointsPerSecond = Σ(building rate × count × 2^building upgrades × synergies) × 1.5^tier × boosts + autoClicks`
`boosts = 3^attunement × (1 + 1% per Runeclicker achievement)` (×2 during Daeyalt, ×7 during a frenzy, ×15 during a wrath frenzy, ×0.5 while drained)

The achievement bonus counts the character's unlocked Runeclicker
achievements (17 in all, so up to +17%). It isn't saved with the game; the
panel reads it from the achievements each tick.

Clicks get a smaller share of each prestige than buildings (`CLICK_TIER_BASE`
1.25 against `TIER_INCOME_BASE` 1.5): by Wrath buildings are ×292 and clicks
×23. Clicking carries the first tiers; later the buildings do, and clicking
mostly adds through "Practised hands" (3% of a second of building income per
click). Prestige costs grow much faster than income (see below), so the
multiplier speeds up the rebuild, not the tier.

## Prestige tiers

Real Runecrafting unlock order, 15 tiers: Air, Mind, Water, Earth, Fire, Body,
Cosmic, Chaos, Astral, Nature, Law, Death, Blood, Soul, Wrath.

`cost = xpForLevel(PRESTIGE_LEVELS[tier]) × 3^tier × ASCENSION_COST_FACTOR^ascensions`

The base is the **real OSRS experience** for a level, via the authentic
`xpForLevel` formula; each tier has its own level in the `PRESTIGE_LEVELS`
table. The `× 3^tier` is there because income grows every prestige while
shop prices stay flat, and bigger buildings unlock on the way up: without a
steep ramp the late tiers took seconds (in v1.0 a full ascension took under 7
minutes of clicking).

| Prestige | Level | Cost | Unlocks |
|---|---|---|---|
| Air → Mind | 28 | 10,824 | |
| Mind → Water | 30 | 40,089 | |
| Water → Earth | 28 | 97,416 | |
| Earth → Fire | 30 | 360,801 | Abyss runner |
| Fire → Body | 34 | 1,638,144 | |
| Body → Cosmic | 41 | 10,004,553 | |
| Cosmic → Chaos | 52 | 90,148,140 | Blood altar runner |
| Chaos → Astral | 68 | 1,323,204,984 | |
| Astral → Nature | 87 | 26,062,220,934 | |
| Nature → Law | 98 | 232,369,742,898 | Guardians of the Rift |
| Law → Death | 115 | 3,752,885,353,707 | |
| Death → Blood | 118 | 15,152,991,759,054 | |
| Blood → Soul | 120 | ~55.4 trillion | Runespan siphon |
| Soul → Wrath | 135 | ~734 trillion | |
| Wrath → Ascend | 133 | ~1.81 quadrillion | |

The levels are not strictly rising: a tier where a new building has just
unlocked needs a big jump in cost, the tiers after it less. The cost itself
always rises. Two levels are above 126, the highest (virtual) level in OSRS;
the experience formula simply continues past it.

From about the sixth run on the last costs pass what a 64-bit whole number
holds (~9.2 quintillion); they are still shown with full digits.

**Pacing.** The levels were fitted with `RuneClickerSimulation` so that, for a
player clicking once a second, each tier takes about 1.3× as long as the one
before: about 8 minutes for Air, about 5.5 hours for Wrath. Simulated time to
the first ascension (golden runes and Daeyalt ignored, so real play is a
little faster):

| Player | First ascension | Second run |
|---|---|---|
| Idle only | ~27.5 h | ~28 h |
| 1 click/s | ~23 h | ~25 h |
| 3 clicks/s | ~20 h | ~22.5 h |
| 6 clicks/s | ~17.5 h | ~20 h |

That is about twice as long as before v6 (~11.5 h at 1 click/s). Clicking
fast matters a lot in the first tiers (Air takes 1h at idle, 8 min at 1/s,
1.5 min at 6/s) and little in the last ones (Wrath: 5h46m idle, 4h33m at
6/s).

To retune, run `RuneClickerSimulation` with the arguments `fit 5.4 1.3 1`
(hours for the Wrath tier, growth per tier, clicks per second): it prints a
suggested level table. Or change one level and rerun the pacing table; one
level is about 10% more cost. Refit after any change to buildings, synergies
or multipliers.

**After ascension** all prestige costs are multiplied by
`ASCENSION_COST_FACTOR^ascensions` (factor 6.5). It has to be well above
attunement's ×3 income per point, otherwise each ascension makes the next run
easier; at 6.5 the second run takes an hour or two longer than the first
(its early tiers are quicker, its late tiers slower).
Set the factor to 1.0 to disable.

History: ×10/tier (diverged) → ×3/tier → OSRS XP to level 99 (too fast) → OSRS
XP to level 126 + per-ascension scaling ×2 (v1.0; late tiers took seconds) →
fitted level table × 2^tier, ascension ×4 → four more buildings, tier unlocks
and ownership milestones; refitted table × 4^tier, ascension ×5 → synergies
(they cut a run from ~11 h to under 5 h on the old table); table refitted →
v6: prestige ×1.5 buildings / ×1.25 clicks instead of ×2 for all, buyable
building upgrades instead of free milestones, refitted table × 3^tier for a
run about twice as long, ascension ×6.5.

## Ascension (second prestige layer)

Past Wrath, the prestige button becomes **Ascend the Runespan**: everything
resets and you gain 1 Runespan point, spent on permanent perks (hidden until
your first ascension):

- **Wizard Finix's help** — auto-click 1/s per level (repeatable)
- **Pouch keeper** — pouches survive prestige
- **Perfect Ourania** — ZMI never fails
- **Golden magnetism** — golden (and dark) runes appear twice as often
- **Runespan attunement** — ×3 all income, repeatable and stacking
- **Guild records** — each building's first two building upgrades survive
  prestige (not ascension)
- **Head start** — every rune tier starts with 10 of each of the first five
  buildings

Perk counts are saved as a list in `PERK_NAMES` order, so new perks only go
at the end; an older save simply has fewer counts and the new perks unowned.

## Shop upgrades

Repeatable cost = `baseCost × 1.15^owned`; reset on prestige. A plain click
on Buy buys one, Shift-click up to 10, Ctrl-click as many as the points allow.

The Upgrades, Building upgrades, Synergies and Runespan perks sections fold
away when their header is clicked (all open on start; not saved). Numbers are
shown with full digits (`NumberText`), however large, unless the player turns
on **Short number names** in the config ("1.234 billion").

| Upgrade | Effect | Base cost |
|---|---|---|
| <tier> talisman | +1 point/click | 50 |
| Rune essence miner | +0.5/s | 200 |
| Pure essence miner | +2/s | 1,500 |
| Abyssal leech | +8/s | 10,000 |
| ZMI altar trips | +30/s, 10% of seconds yield 0 | 75,000 |
| Wicked hood | +150/s | 400,000 |
| Abyss runner (from Fire) | +750/s | 2,400,000 |
| Blood altar runner (from Chaos) | +4,000/s | 15,000,000 |
| Guardians of the Rift (from Law) | +20,000/s | 90,000,000 |
| Runespan siphon (from Soul) | +100,000/s | 540,000,000 |

The four big buildings only appear in the shop from their rune tier on
(`UPGRADE_UNLOCK_TIERS`), so they are locked again after an ascension. The
shop shows a "??? — unlocks at X runes" line for the next one.

**Building upgrades:** five one-off purchases per idle building, each
doubling that building's output. Upgrade k is offered once 1, 10, 25, 50 or
100 of the building are owned (`BUILDING_UPGRADE_COUNTS`) and costs the
building's base cost × 10, 50, 500, 50,000 or 5,000,000
(`BUILDING_UPGRADE_COST_FACTORS`). They reset on prestige. Names are RS gear
and lore (`BUILDING_UPGRADE_NAMES`), e.g. Iron → Rune pickaxes for the Rune
essence miner. Talismans have none. Before v6 the same doublings at 10 / 25 /
50 / 100 owned were free.

**Synergies:** one-off purchases that make buildings boost each other. Each
building feeds the next bigger one: with the synergy owned, the target gets
+2% output for every one of the source building owned
(`SYNERGY_PERCENT_PER_SOURCE`). They reset on prestige like the rest of the
shop. A synergy is offered once its target's rune tier is reached and at
least one of the target is owned; the shop shows a row only while it can be
bought, and owned ones collapse into a "Synergies — n of 9 active" line.

| Synergy | Source → target | Cost |
|---|---|---|
| Essence sorting | Rune essence miner → Pure essence miner | 15,000 |
| Essence bait | Pure essence miner → Abyssal leech | 100,000 |
| Abyssal shortcuts | Abyssal leech → ZMI altar trips | 750,000 |
| Ourania offcuts | ZMI altar trips → Wicked hood | 4,000,000 |
| Hooded runners | Wicked hood → Abyss runner | 24,000,000 |
| Blood trail | Abyss runner → Blood altar runner | 150,000,000 |
| Blood for the rift | Blood altar runner → Guardians of the Rift | 900,000,000 |
| Guardian siphons | Guardians of the Rift → Runespan siphon | 5,400,000,000 |
| Practised hands | every click also earns 3% of one second of building income | 250,000 |

Building synergies cost 10× the target's base cost. "Practised hands" needs
any one building; it counts building income before auto-clicks, and crits
and Wizard Finix's auto-clicks include it.

One-offs: pouch ladder Small→Colossal (500 / 5k / 50k / 500k / 5M, each ×2
points/click); Daeyalt shard infusion (25,000, then an activatable ×2-for-60s
boost on a 5-min cooldown).

## Achievements

The Achievements tab shows 17 solo achievements and Party Champion. Solo
achievements cover lifetime points, clicks, prestiges, tiers, ascension,
golden runes caught and missed, dark runes, crits, pouches, spending and
attunement. Each contributes 1% to income. Party Champion requires a clear
lead by lifetime points on a party leaderboard with at least two players.
It grants no income bonus.

The original `skedpojkar` profile group stores unlocks under `achievements`
and game state under `runeClicker`. Unlocks are comma-separated enum names.
Retain existing IDs when writing so older versions can still read them.
Only the 18 current achievements appear in the sidebar.

## Persistence

Per character via `setRSProfileConfiguration`, one pipe-delimited string
(`STATE_KEY`), versioned (currently v6, which added the owned building
upgrades as a bitmask; v5 added the synergies; older saves load with
defaults). A save from before v6 is given the building upgrades its counts
had already earned as free milestones, so its income doesn't drop. Points
are stored as `double`. Autosave every ~10 s and on prestige/purchase.

**No offline or logged-out progress.** The panel checks real game state each
tick: logging out freezes the clicker, logging in loads the character's state
before any income accrues. Saves refuse to write unless the active character
matches the loaded state, and a transient missing-save read keeps in-memory
progress rather than wiping it — these guard against the login-timing wipe bug
found in an early build.

A save that can't be read (corrupt) is copied to the `runeClickerCorruptBackup`
key before a fresh state replaces it, so it can still be inspected or
repaired; a warning naming the key is logged. When the plugin is turned off,
the clicker saves and stops its timer.

A **Reset progress** button (bottom of the tab) wipes clicker state for the
current character after confirmation; achievements are kept.

## Look

The top of the tab is a stage for the rune (`RuneStage`): a glow behind it in
the rune's colour that brightens on each click, floating "+N" numbers
(bigger and orange on crits), crit embers, and on prestige a flash ring while
the glow fades to the new rune's colour and the rune pops in. Crit embers
come in shades of the rune's colour, some as tiny copies of the rune. Golden
runes (`GoldenRune`) appear on the stage beside the rune: a gilded copy of
the current rune with a halo, a sparkle, and a ring showing the time left. A
dark rune is the same with a shadowed copy and a crimson glow.

Below it: active boosts counting down, points (rolling smoothly up to the
real total over each second; spending shows at once) and rates (their font
shrinks to fit the sidebar), and a bar to the next prestige (`PrestigeBar`) with the
share done and a rough time left, from the last minute's income
(`RateMeter`). The shop starts with the buildings you own as item icons with
OSRS-style stack counts (`BuildingStrip`). Shop rows are dimmed while you
can't afford them, with the cost in green or red, and building tooltips say
what each produces, its share of your idle income and how long one takes to
pay for itself. At the bottom a news ticker (`NewsTicker`) shows a headline
from `clicker_news.txt` every 20 s; a line can be held back until a rune
tier with a `tier|` prefix. It can be turned off in the config.

Under the shop, above the stats, a small graph shows income over the last
hour (`IncomeGraph`, fed by `IncomeHistory`): points per second averaged over
30 s, on a log scale, with gold lines at prestiges. It isn't saved.

The prestige confirmation says what's coming: the new multipliers, what is
kept, the building that unlocks, and the cost of the prestige after it.

The components take their sprites from the panel and need nothing else from
RuneLite, so they can be drawn outside the client.

## Ideas / not done

- Idle-only play is slow in the first tiers: until the first miners pay off,
  the only income is clicking. An idle-only player needs about an hour each
  for Air and Mind, against 8 and 11 minutes at 1 click/s. Raising the Rune
  essence miner's rate would help idle players without changing much for
  clickers (an earlier test: 0.5/s → 1.5/s barely moved the clicking times).
