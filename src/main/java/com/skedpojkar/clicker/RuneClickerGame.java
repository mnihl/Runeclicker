package com.skedpojkar.clicker;

import com.google.common.primitives.Ints;
import java.util.Arrays;
import java.util.Random;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The rules and state of Runeclicker, with no UI and no RuneLite in it. Time
 * and randomness are passed in, so tests and the simulation control both.
 * The constants are balance numbers; RUNECLICKER_DESIGN.md explains them.
 */
@Getter
public class RuneClickerGame
{
	public static final int STATE_VERSION = 6;

	public static final int BULK_BUY_COUNT = 10;

	public static final String[] RUNE_NAMES = {
		"Air", "Mind", "Water", "Earth", "Fire", "Body", "Cosmic", "Chaos",
		"Astral", "Nature", "Law", "Death", "Blood", "Soul", "Wrath",
	};
	public static final int MAX_TIER = RUNE_NAMES.length - 1;
	public static final int NATURE_TIER = 9;

	// Income multiplier per rune tier; clicks get less than buildings
	public static final double TIER_INCOME_BASE = 1.5;
	public static final double CLICK_TIER_BASE = 1.25;
	public static final double ATTUNEMENT_MULTIPLIER = 3;

	// Repeatable shop upgrades: cost = base * 1.15^owned. Index 0 adds to points
	// per click and is named after the current rune; the rest earn per second.
	public static final String[] UPGRADE_NAMES = {
		"talisman", "Rune essence miner", "Pure essence miner",
		"Abyssal leech", "ZMI altar trips", "Wicked hood",
		"Abyss runner", "Blood altar runner", "Guardians of the Rift", "Runespan siphon",
	};
	public static final double[] UPGRADE_BASE_COSTS = {
		50, 200, 1_500, 10_000, 75_000, 400_000,
		2_400_000, 15_000_000, 90_000_000, 540_000_000,
	};
	public static final double[] UPGRADE_IDLE_RATES = {
		0, 0.5, 2, 8, 30, 150,
		750, 4_000, 20_000, 100_000,
	};
	// The rune tier from which each upgrade is sold, in rising order
	public static final int[] UPGRADE_UNLOCK_TIERS = {0, 0, 0, 0, 0, 0, 4, 7, 10, 13};
	public static final double UPGRADE_COST_GROWTH = 1.15;

	// Building upgrades: one-off, each doubling one building. Upgrade k is sold
	// once COUNTS[k] are owned, for the base cost x COST_FACTORS[k].
	public static final int[] BUILDING_UPGRADE_COUNTS = {1, 10, 25, 50, 100};
	public static final double[] BUILDING_UPGRADE_COST_FACTORS = {10, 50, 500, 50_000, 5_000_000};
	public static final int BUILDING_UPGRADES_PER_BUILDING = BUILDING_UPGRADE_COUNTS.length;
	public static final String[][] BUILDING_UPGRADE_NAMES = {
		{},
		{"Iron pickaxes", "Steel pickaxes", "Mithril pickaxes", "Adamant pickaxes", "Rune pickaxes"},
		{"Varrock armour", "Prospector helmets", "Prospector jackets", "Dragon pickaxes", "Crystal pickaxes"},
		{"Leech wrangling", "Tentacle grips", "Rift tuning", "Abyssal bloodlines", "Leech queen"},
		{"Ourania teleports", "Eniola's discount", "Ladder runners", "Chaos blessings", "Ourania regulars"},
		{"Hood polish", "Extra hood charges", "Omni-talismans", "Hood of many runes", "Wicked weave"},
		{"Graceful outfits", "Stamina potions", "Pouch repairs", "Abyssal pathfinding", "Runner's high"},
		{"Dark essence chisels", "Arceuus favour", "Blood essence", "Zeah shortcuts", "Blood moon"},
		{"Guardian fragments", "Catalytic cells", "Elemental cells", "Barrier repairs", "Great Guardian's blessing"},
		{"Floating essence", "Runespan islands", "Siphon nodes", "Esswraith hunting", "Runespan mastery"},
	};

	// Synergies: one-off. The target building gets +2% for every source building
	// owned. The last one instead adds a share of building income to each click.
	public static final String[] SYNERGY_NAMES = {
		"Essence sorting", "Essence bait", "Abyssal shortcuts", "Ourania offcuts",
		"Hooded runners", "Blood trail", "Blood for the rift", "Guardian siphons",
		"Practised hands",
	};
	public static final int[] SYNERGY_SOURCES = {1, 2, 3, 4, 5, 6, 7, 8, -1};
	public static final int[] SYNERGY_TARGETS = {2, 3, 4, 5, 6, 7, 8, 9, -1};
	public static final double[] SYNERGY_COSTS = {
		15_000, 100_000, 750_000, 4_000_000,
		24_000_000, 150_000_000, 900_000_000, 5_400_000_000d,
		250_000,
	};
	public static final int SYNERGY_CLICK = SYNERGY_NAMES.length - 1;
	public static final double SYNERGY_PERCENT_PER_SOURCE = 2;
	public static final double SYNERGY_CLICK_SHARE = 0.03;
	public static final int ZMI_INDEX = 4;
	public static final double ZMI_FAIL_CHANCE = 0.10;

	// One-off pouch ladder: each stage doubles points per click
	public static final String[] POUCH_NAMES = {"Small pouch", "Medium pouch", "Large pouch", "Giant pouch", "Colossal pouch"};
	public static final double[] POUCH_COSTS = {500, 5_000, 50_000, 500_000, 5_000_000};

	// Daeyalt: bought once, then an activatable x2 boost
	public static final double DAEYALT_COST = 25_000;
	public static final int DAEYALT_BOOST_SECONDS = 60;
	public static final int DAEYALT_COOLDOWN_SECONDS = 300;

	public static final double CRIT_CHANCE = 0.05;
	public static final int CRIT_MULTIPLIER = 10;

	// Golden rune: a points jackpot or a temporary frenzy, 50/50
	public static final int GOLDEN_MIN_WAIT_S = 180;
	public static final int GOLDEN_EXTRA_WAIT_S = 420;
	public static final int GOLDEN_VISIBLE_S = 10;
	public static final int FRENZY_SECONDS = 30;
	public static final int FRENZY_MULTIPLIER = 7;

	// Dark rune: sometimes appears instead of a golden one, and is a gamble
	public static final double DARK_CHANCE = 0.2;
	public static final double DARK_JACKPOT_CHANCE = 0.45;
	public static final double DARK_WRATH_CHANCE = 0.15; // the rest is a drain
	public static final double DARK_JACKPOT_FACTOR = 2; // x a golden jackpot
	public static final int WRATH_FRENZY_SECONDS = 15;
	public static final int WRATH_FRENZY_MULTIPLIER = 15;
	public static final int DRAIN_SECONDS = 30;
	public static final double DRAIN_MULTIPLIER = 0.5;

	public enum DarkOutcome
	{
		JACKPOT, WRATH_FRENZY, DRAIN
	}

	/** One click on a dark rune; {@code gained} is 0 unless it was a jackpot. */
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static final class DarkCatch
	{
		public final DarkOutcome outcome;
		public final double gained;
	}

	/** One click of the rune. */
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static final class Click
	{
		public final double gained;
		public final boolean crit;
	}

	public static final double ACHIEVEMENT_BONUS_PERCENT = 1;

	// Runespan perks, 1 point each
	public static final int PERK_AUTO_CLICK = 0;
	public static final int PERK_POUCH_KEEPER = 1;
	public static final int PERK_PERFECT_ZMI = 2;
	public static final int PERK_GOLDEN_MAGNET = 3;
	public static final int PERK_ATTUNEMENT = 4;
	public static final int PERK_GUILD_RECORDS = 5;
	public static final int PERK_HEAD_START = 6;
	// Saved as a list of counts in this order: only ever add to the end
	public static final String[] PERK_NAMES = {
		"Wizard Finix's help", "Pouch keeper", "Perfect Ourania", "Golden magnetism", "Runespan attunement",
		"Guild records", "Head start",
	};
	public static final String[] PERK_DESCRIPTIONS = {
		"Auto-clicks the rune once per second per level (full click value).",
		"Pouches survive prestige.",
		"ZMI altar trips never fail.",
		"Golden and dark runes appear twice as often.",
		"All income x3, permanently. Stacks.",
		"Each building's first two upgrades survive prestige (not ascension).",
		"Every rune tier starts with 10 of each of the first five buildings.",
	};
	public static final boolean[] PERK_REPEATABLE = {true, false, false, false, true, false, false};
	public static final int GUILD_RECORDS_UPGRADES = 2;
	public static final int HEAD_START_BUILDINGS = 5;
	public static final int HEAD_START_COUNT = 10;

	// Prestige cost = OSRS experience for the tier's level x 3^tier x 6.5^ascensions.
	// The levels are fitted for pacing and needn't rise, but the costs must. To
	// retune, run RuneClickerSimulation with "fit 5.4 1.3 1".
	public static final int[] PRESTIGE_LEVELS = {
		28, 30, 28, 30, 34, 41, 52, 68, 87, 98, 115, 118, 120, 135, 133,
	};
	public static final double PRESTIGE_TIER_FACTOR = 3.0;
	// Must stay well above attunement's x3, or each run is easier than the last
	public static final double ASCENSION_COST_FACTOR = 6.5;

	@Getter(AccessLevel.NONE)
	private final Random random;

	// Persisted per character (see serialize/load)
	private int tier;
	private double points;
	private int ascensions;
	@Getter(AccessLevel.NONE)
	private final int[] upgradeCounts = new int[UPGRADE_NAMES.length];
	private int pouchLevel;
	private boolean daeyaltOwned;
	private double lifetimePoints;
	private long totalClicks;
	private int totalPrestiges;
	private long goldenSeen;
	private long goldenCaught;
	private long critCount;
	@Getter(AccessLevel.NONE)
	private final int[] perkCounts = new int[PERK_NAMES.length];
	@Getter(AccessLevel.NONE)
	private int synergyMask; // bit s: synergy s is owned
	@Getter(AccessLevel.NONE)
	private long buildingUpgradeMask; // bit (building * 5 + k): its upgrade k is owned

	// Not persisted: temporary boosts end when the client closes
	private long daeyaltBoostEndMs;
	private long daeyaltCooldownEndMs;
	private long frenzyEndMs;
	private int frenzyMultiplier = FRENZY_MULTIPLIER;
	private long drainEndMs;
	// Not persisted: the panel sets it from the unlocked achievements
	private int achievementBonusCount;

	public RuneClickerGame(Random random)
	{
		this.random = random;
	}

	public int getUpgradeCount(int idx)
	{
		return upgradeCounts[idx];
	}

	public int getPerkCount(int idx)
	{
		return perkCounts[idx];
	}

	private boolean hasPerk(int idx)
	{
		return perkCounts[idx] > 0;
	}

	// ---- Income ----

	/** What the rune tier multiplies building income by. */
	public double tierMultiplier()
	{
		return Math.pow(TIER_INCOME_BASE, tier);
	}

	/** What the rune tier multiplies click income by. */
	public double clickTierMultiplier()
	{
		return Math.pow(CLICK_TIER_BASE, tier);
	}

	/** Everything that applies to all income, clicks and idle alike. */
	public double boostMultiplier(long nowMs)
	{
		return Math.pow(ATTUNEMENT_MULTIPLIER, perkCounts[PERK_ATTUNEMENT]) * achievementMultiplier()
			* (isDaeyaltActive(nowMs) ? 2 : 1)
			* (isFrenzyActive(nowMs) ? frenzyMultiplier : 1)
			* (isDrainActive(nowMs) ? DRAIN_MULTIPLIER : 1);
	}

	public void setAchievementBonusCount(int count)
	{
		achievementBonusCount = Math.max(0, count);
	}

	public double achievementMultiplier()
	{
		return 1 + achievementBonusCount * ACHIEVEMENT_BONUS_PERCENT / 100;
	}

	/** Everything building income is multiplied by. */
	public double globalMultiplier(long nowMs)
	{
		return tierMultiplier() * boostMultiplier(nowMs);
	}

	/** Points per click without crits. */
	public double pointsPerClick(long nowMs)
	{
		double perClick = (1 + upgradeCounts[0]) * Math.pow(2, pouchLevel) * clickTierMultiplier();
		if (isSynergyOwned(SYNERGY_CLICK))
		{
			perClick += SYNERGY_CLICK_SHARE * buildingIncome(zmiYieldFactor()) * tierMultiplier();
		}
		return perClick * boostMultiplier(nowMs);
	}

	/** The share of its output ZMI yields on average. */
	public double zmiYieldFactor()
	{
		return hasPerk(PERK_PERFECT_ZMI) ? 1 : 1 - ZMI_FAIL_CHANCE;
	}

	/** What owned synergies multiply this building's output by. */
	public double synergyMultiplier(int idx)
	{
		double percent = 0;
		for (int s = 0; s < SYNERGY_NAMES.length; s++)
		{
			if (isSynergyOwned(s) && SYNERGY_TARGETS[s] == idx)
			{
				percent += SYNERGY_PERCENT_PER_SOURCE * upgradeCounts[SYNERGY_SOURCES[s]];
			}
		}
		return 1 + percent / 100;
	}

	/** What all owned of a building produce per second, before the global multiplier. */
	public double buildingRate(int idx)
	{
		return UPGRADE_IDLE_RATES[idx] * upgradeCounts[idx] * Math.pow(2, ownedBuildingUpgrades(idx))
			* synergyMultiplier(idx);
	}

	/** All buildings together per second, before the global multiplier. */
	private double buildingIncome(double zmiYield)
	{
		double sum = 0;
		for (int i = 1; i < UPGRADE_NAMES.length; i++)
		{
			sum += buildingRate(i) * (i == ZMI_INDEX ? zmiYield : 1);
		}
		return sum;
	}

	private double idleIncome(double zmiYield, long nowMs)
	{
		return buildingIncome(zmiYield) * globalMultiplier(nowMs)
			+ perkCounts[PERK_AUTO_CLICK] * pointsPerClick(nowMs);
	}

	/** Idle income per second with ZMI at its average yield, auto-clicks included. */
	public double pointsPerSecondExpected(long nowMs)
	{
		return idleIncome(zmiYieldFactor(), nowMs);
	}

	/** Adds points to both the spendable balance and the lifetime total. */
	public void gainPoints(double amount)
	{
		points += amount;
		lifetimePoints += amount;
	}

	public Click click(long nowMs)
	{
		totalClicks++;
		double gained = pointsPerClick(nowMs);
		boolean crit = random.nextDouble() < CRIT_CHANCE;
		if (crit)
		{
			gained *= CRIT_MULTIPLIER;
			critCount++;
		}
		gainPoints(gained);
		return new Click(gained, crit);
	}

	/** One second of real idle income: ZMI rolls its failure here. Returns what was earned. */
	public double tick(long nowMs)
	{
		boolean zmiFails = !hasPerk(PERK_PERFECT_ZMI) && random.nextDouble() < ZMI_FAIL_CHANCE;
		double income = idleIncome(zmiFails ? 0 : 1, nowMs);
		gainPoints(income);
		return income;
	}

	// ---- Shop ----

	/** Takes the cost from the balance, or returns false if there isn't enough. */
	private boolean spend(double cost)
	{
		if (points < cost)
		{
			return false;
		}
		points -= cost;
		return true;
	}

	public double upgradeCost(int idx)
	{
		return UPGRADE_BASE_COSTS[idx] * Math.pow(UPGRADE_COST_GROWTH, upgradeCounts[idx]);
	}

	public boolean isUpgradeUnlocked(int idx)
	{
		return tier >= UPGRADE_UNLOCK_TIERS[idx];
	}

	/** The first upgrade the current tier doesn't sell yet, or -1. */
	public int nextLockedUpgrade()
	{
		return IntStream.range(0, UPGRADE_NAMES.length).filter(i -> !isUpgradeUnlocked(i)).findFirst().orElse(-1);
	}

	/** The building that first appears in the shop at this rune tier, or -1. */
	public static int upgradeUnlockingAt(int tier)
	{
		return tier > 0 ? Ints.indexOf(UPGRADE_UNLOCK_TIERS, tier) : -1;
	}

	/** Buys up to {@code max} of an upgrade, as far as the points go. Returns how many were bought. */
	public int buyUpgrade(int idx, int max)
	{
		int bought = 0;
		while (bought < max && isUpgradeUnlocked(idx) && spend(upgradeCost(idx)))
		{
			upgradeCounts[idx]++;
			bought++;
		}
		return bought;
	}

	private static long buildingUpgradeBit(int building, int k)
	{
		return 1L << (building * BUILDING_UPGRADES_PER_BUILDING + k);
	}

	public boolean isBuildingUpgradeOwned(int building, int k)
	{
		return (buildingUpgradeMask & buildingUpgradeBit(building, k)) != 0;
	}

	/** How many of one building's upgrades are owned. */
	public int ownedBuildingUpgrades(int building)
	{
		long all = buildingUpgradeBit(building + 1, 0) - buildingUpgradeBit(building, 0);
		return Long.bitCount(buildingUpgradeMask & all);
	}

	/** How many building upgrades are owned in total. */
	public int ownedBuildingUpgradeCount()
	{
		return Long.bitCount(buildingUpgradeMask);
	}

	public static double buildingUpgradeCost(int building, int k)
	{
		return UPGRADE_BASE_COSTS[building] * BUILDING_UPGRADE_COST_FACTORS[k];
	}

	/** Whether enough of the building are owned for this upgrade to be sold (owned or not). */
	public boolean isBuildingUpgradeOffered(int building, int k)
	{
		return building >= 1 && isUpgradeUnlocked(building) && upgradeCounts[building] >= BUILDING_UPGRADE_COUNTS[k];
	}

	public boolean buyBuildingUpgrade(int building, int k)
	{
		if (isBuildingUpgradeOwned(building, k) || !isBuildingUpgradeOffered(building, k)
			|| !spend(buildingUpgradeCost(building, k)))
		{
			return false;
		}
		buildingUpgradeMask |= buildingUpgradeBit(building, k);
		return true;
	}

	public boolean isSynergyOwned(int idx)
	{
		return (synergyMask & 1 << idx) != 0;
	}

	/** Whether a synergy is sold (owned or not): it needs its target building, the click synergy any building. */
	public boolean isSynergyOffered(int idx)
	{
		if (idx == SYNERGY_CLICK)
		{
			return IntStream.range(1, UPGRADE_NAMES.length).anyMatch(i -> upgradeCounts[i] > 0);
		}
		int target = SYNERGY_TARGETS[idx];
		return isUpgradeUnlocked(target) && upgradeCounts[target] > 0;
	}

	public boolean buySynergy(int idx)
	{
		if (isSynergyOwned(idx) || !isSynergyOffered(idx) || !spend(SYNERGY_COSTS[idx]))
		{
			return false;
		}
		synergyMask |= 1 << idx;
		return true;
	}

	public int ownedSynergyCount()
	{
		return Integer.bitCount(synergyMask);
	}

	public boolean hasAllPouches()
	{
		return pouchLevel >= POUCH_NAMES.length;
	}

	/** Cost of the next pouch. Only valid while {@link #hasAllPouches()} is false. */
	public double nextPouchCost()
	{
		return POUCH_COSTS[pouchLevel];
	}

	public boolean buyPouch()
	{
		if (hasAllPouches() || !spend(nextPouchCost()))
		{
			return false;
		}
		pouchLevel++;
		return true;
	}

	public boolean buyDaeyalt()
	{
		if (daeyaltOwned || !spend(DAEYALT_COST))
		{
			return false;
		}
		daeyaltOwned = true;
		return true;
	}

	/** Starts the Daeyalt boost if it is owned and off cooldown. */
	public boolean activateDaeyalt(long nowMs)
	{
		if (!daeyaltOwned || nowMs < daeyaltCooldownEndMs)
		{
			return false;
		}
		daeyaltBoostEndMs = nowMs + DAEYALT_BOOST_SECONDS * 1000L;
		daeyaltCooldownEndMs = nowMs + DAEYALT_COOLDOWN_SECONDS * 1000L;
		return true;
	}

	public boolean isDaeyaltActive(long nowMs)
	{
		return nowMs < daeyaltBoostEndMs;
	}

	public boolean isFrenzyActive(long nowMs)
	{
		return nowMs < frenzyEndMs;
	}

	public boolean isDrainActive(long nowMs)
	{
		return nowMs < drainEndMs;
	}

	// ---- Golden and dark runes ----

	/** Seconds until the next golden or dark rune should appear (a fresh roll each call). */
	public int nextGoldenWaitSeconds()
	{
		int wait = GOLDEN_MIN_WAIT_S + random.nextInt(GOLDEN_EXTRA_WAIT_S);
		return hasPerk(PERK_GOLDEN_MAGNET) ? wait / 2 : wait;
	}

	public void goldenAppeared()
	{
		goldenSeen++;
	}

	/** Catches a golden rune. Returns the jackpot gained, or 0 if a frenzy started instead. */
	public double catchGolden(long nowMs)
	{
		goldenCaught++;
		if (random.nextBoolean())
		{
			return gainJackpot(1, nowMs);
		}
		startFrenzy(FRENZY_MULTIPLIER, FRENZY_SECONDS, nowMs);
		return 0;
	}

	/** Rolls whether the next rune to appear is dark instead of golden. */
	public boolean rollDarkRune()
	{
		return random.nextDouble() < DARK_CHANCE;
	}

	/** Clicks a dark rune. It doesn't count as a golden one. */
	public DarkCatch catchDark(long nowMs)
	{
		double roll = random.nextDouble();
		if (roll < DARK_JACKPOT_CHANCE)
		{
			return new DarkCatch(DarkOutcome.JACKPOT, gainJackpot(DARK_JACKPOT_FACTOR, nowMs));
		}
		if (roll < DARK_JACKPOT_CHANCE + DARK_WRATH_CHANCE)
		{
			startFrenzy(WRATH_FRENZY_MULTIPLIER, WRATH_FRENZY_SECONDS, nowMs);
			return new DarkCatch(DarkOutcome.WRATH_FRENZY, 0);
		}
		drainEndMs = nowMs + DRAIN_SECONDS * 1000L;
		return new DarkCatch(DarkOutcome.DRAIN, 0);
	}

	/** A solid chunk relative to your economy, with a floor for the early game. */
	private double gainJackpot(double factor, long nowMs)
	{
		double jackpot = factor * Math.max(500,
			Math.max(pointsPerClick(nowMs) * 50, pointsPerSecondExpected(nowMs) * 300));
		gainPoints(jackpot);
		return jackpot;
	}

	private void startFrenzy(int multiplier, int seconds, long nowMs)
	{
		frenzyMultiplier = multiplier;
		frenzyEndMs = nowMs + seconds * 1000L;
	}

	// ---- Prestige and ascension ----

	public double prestigeCost()
	{
		return prestigeCost(tier, ascensions);
	}

	public static double prestigeCost(int tier, int ascensions)
	{
		return Math.floor(xpForLevel(PRESTIGE_LEVELS[tier]) * Math.pow(PRESTIGE_TIER_FACTOR, tier)
			* Math.pow(ASCENSION_COST_FACTOR, ascensions));
	}

	/** What the prestige after the next one will cost. */
	public double prestigeCostAfterNext()
	{
		return isAscensionNext() ? prestigeCost(0, ascensions + 1) : prestigeCost(tier + 1, ascensions);
	}

	/** Total OSRS experience required to reach the given level. */
	public static double xpForLevel(int level)
	{
		double xp = 0;
		for (int lvl = 1; lvl < level; lvl++)
		{
			xp += Math.floor(lvl + 300 * Math.pow(2, lvl / 7.0));
		}
		return Math.floor(xp / 4);
	}

	/** True at Wrath, where the next prestige is an ascension instead. */
	public boolean isAscensionNext()
	{
		return tier >= MAX_TIER;
	}

	public boolean canPrestige()
	{
		return points >= prestigeCost();
	}

	/**
	 * Resets points and the shop and moves up one rune tier, or at Wrath ascends:
	 * back to Air with one more Runespan point. Returns false (and changes
	 * nothing) if the cost isn't met.
	 */
	public boolean prestige()
	{
		if (!canPrestige())
		{
			return false;
		}
		boolean ascend = isAscensionNext();
		points = 0;
		Arrays.fill(upgradeCounts, 0);
		if (hasPerk(PERK_HEAD_START))
		{
			Arrays.fill(upgradeCounts, 1, HEAD_START_BUILDINGS + 1, HEAD_START_COUNT);
		}
		synergyMask = 0;
		long kept = 0;
		for (int b = 1; b < UPGRADE_NAMES.length && !ascend && hasPerk(PERK_GUILD_RECORDS); b++)
		{
			kept |= buildingUpgradeBit(b, GUILD_RECORDS_UPGRADES) - buildingUpgradeBit(b, 0);
		}
		buildingUpgradeMask &= kept;
		if (ascend || !hasPerk(PERK_POUCH_KEEPER))
		{
			pouchLevel = 0;
		}
		daeyaltOwned = false;
		endBoosts();
		totalPrestiges++;
		tier = ascend ? 0 : tier + 1;
		ascensions += ascend ? 1 : 0;
		return true;
	}

	private void endBoosts()
	{
		daeyaltBoostEndMs = 0;
		daeyaltCooldownEndMs = 0;
		frenzyEndMs = 0;
		drainEndMs = 0;
	}

	public int unspentRunespanPoints()
	{
		return ascensions - Arrays.stream(perkCounts).sum();
	}

	public boolean isPerkMaxed(int idx)
	{
		return !PERK_REPEATABLE[idx] && hasPerk(idx);
	}

	public boolean buyPerk(int idx)
	{
		if (unspentRunespanPoints() < 1 || isPerkMaxed(idx))
		{
			return false;
		}
		perkCounts[idx]++;
		return true;
	}

	// ---- Persistence ----

	/** True once this state holds anything worth protecting from an accidental wipe. */
	public boolean hasProgress()
	{
		return lifetimePoints > 0 || tier > 0 || totalClicks > 0;
	}

	/** Back to a new game, with some points if an old cookie-clicker count is migrated. */
	public void reset(double startingPoints)
	{
		// The shortest valid save: version 1, where everything else gets its default
		load("1|0|" + startingPoints + "|0|0|0|0");
		endBoosts();
	}

	/** The whole persisted state as one pipe-delimited string, version first. */
	public String serialize()
	{
		return STATE_VERSION + "|" + tier + "|" + points + "|" + ascensions
			+ "|" + pouchLevel + "|" + (daeyaltOwned ? "1" : "0") + "|" + Ints.join(",", upgradeCounts)
			+ "|" + lifetimePoints + "|" + totalClicks + "|" + totalPrestiges
			+ "|0|" + Ints.join(",", perkCounts) // field 10 is unused (was milestones), kept for the save layout
			+ "|" + goldenSeen + "|" + goldenCaught + "|" + critCount
			+ "|" + synergyMask + "|" + buildingUpgradeMask;
	}

	/**
	 * Loads a string from {@link #serialize()}, including ones written by older
	 * versions (fields they lack get defaults). If it is corrupt the game is
	 * reset to new and false is returned.
	 */
	public boolean load(String stored)
	{
		try
		{
			String[] parts = stored.split("\\|");
			int version = Integer.parseInt(parts[0]);
			tier = Integer.parseInt(parts[1]);
			points = Double.parseDouble(parts[2]);
			ascensions = Integer.parseInt(parts[3]);
			pouchLevel = Integer.parseInt(parts[4]);
			daeyaltOwned = "1".equals(parts[5]);
			parseCounts(parts[6], upgradeCounts);
			lifetimePoints = version >= 2 ? Double.parseDouble(parts[7]) : points;
			totalClicks = version >= 2 ? Long.parseLong(parts[8]) : 0;
			totalPrestiges = version >= 2 ? Integer.parseInt(parts[9]) : tier + ascensions;
			if (version >= 2)
			{
				Long.parseLong(parts[10]); // unused since v6; still checked so a corrupt save is caught
			}
			parseCounts(version >= 2 ? parts[11] : "0", perkCounts);
			goldenSeen = version >= 3 ? Long.parseLong(parts[12]) : 0;
			goldenCaught = version >= 3 ? Long.parseLong(parts[13]) : 0;
			critCount = version >= 4 ? Long.parseLong(parts[14]) : 0;
			synergyMask = version >= 5 ? Integer.parseInt(parts[15]) & (1 << SYNERGY_NAMES.length) - 1 : 0;
			buildingUpgradeMask = version >= 6 ? Long.parseLong(parts[16]) : earnedMilestones();
			return true;
		}
		catch (RuntimeException e)
		{
			reset(0);
			return false;
		}
	}

	/**
	 * Before v6 buildings doubled for free at 10 / 25 / 50 / 100 owned. Grants
	 * the matching building upgrades, so an older save's income doesn't drop.
	 */
	private long earnedMilestones()
	{
		long mask = 0;
		for (int b = 1; b < UPGRADE_NAMES.length; b++)
		{
			for (int k = 1; k < BUILDING_UPGRADES_PER_BUILDING; k++)
			{
				mask |= upgradeCounts[b] >= BUILDING_UPGRADE_COUNTS[k] ? buildingUpgradeBit(b, k) : 0;
			}
		}
		return mask;
	}

	private static void parseCounts(String csv, int[] target)
	{
		String[] counts = csv.split(",");
		for (int i = 0; i < target.length; i++)
		{
			target[i] = i < counts.length ? Integer.parseInt(counts[i]) : 0;
		}
	}
}
