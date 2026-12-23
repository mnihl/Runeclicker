package com.skedpojkar.clicker;

import static com.skedpojkar.clicker.RuneClickerGame.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

/**
 * Tests for Runeclicker's rules. Each method marked @Test is one check;
 * `./gradlew build` runs them all and fails the build if any is wrong.
 */
public class RuneClickerGameTest
{
	private static final double EXACT = 1e-9;
	private static final long NOW = 1_000_000L;

	/** A "random" source that returns whatever the test tells it to. */
	private static class FixedRandom extends Random
	{
		double nextDouble = 0.99; // high = no crit, no ZMI failure
		boolean nextBoolean = true;
		int nextInt = 0;

		@Override
		public double nextDouble()
		{
			return nextDouble;
		}

		@Override
		public boolean nextBoolean()
		{
			return nextBoolean;
		}

		@Override
		public int nextInt(int bound)
		{
			return nextInt;
		}
	}

	private final FixedRandom random = new FixedRandom();
	private final RuneClickerGame game = new RuneClickerGame(random);

	private void prestigeOnce()
	{
		game.gainPoints(game.prestigeCost());
		assertTrue(game.prestige());
	}

	private void prestigeTo(int tier)
	{
		while (game.getTier() != tier)
		{
			prestigeOnce();
		}
	}

	private void ascendOnce()
	{
		prestigeTo(MAX_TIER);
		prestigeOnce();
	}

	private void ascendAndBuyPerk(int perk)
	{
		ascendOnce();
		assertTrue(game.buyPerk(perk));
	}

	/** Buys {@code count} of an upgrade, with plenty of points to spare. */
	private void own(int upgrade, int count)
	{
		game.gainPoints(1e9);
		assertEquals(count, game.buyUpgrade(upgrade, count));
	}

	private RuneClickerGame saveAndLoad()
	{
		RuneClickerGame loaded = new RuneClickerGame(new FixedRandom());
		assertTrue(loaded.load(game.serialize()));
		assertEquals(game.serialize(), loaded.serialize());
		return loaded;
	}

	private void assertIdleIncome(double expected)
	{
		assertEquals(expected, game.pointsPerSecondExpected(NOW), EXACT);
		assertEquals(expected, game.tick(NOW), EXACT);
	}

	// ---- The balance tables ----

	@Test
	public void theTablesFitTogether()
	{
		int upgrades = UPGRADE_NAMES.length;
		assertEquals(upgrades, UPGRADE_BASE_COSTS.length);
		assertEquals(upgrades, UPGRADE_IDLE_RATES.length);
		assertEquals(upgrades, UPGRADE_UNLOCK_TIERS.length);
		for (int i = 2; i < upgrades; i++)
		{
			assertTrue(UPGRADE_NAMES[i], UPGRADE_BASE_COSTS[i] > UPGRADE_BASE_COSTS[i - 1]);
			assertTrue(UPGRADE_NAMES[i], UPGRADE_IDLE_RATES[i] > UPGRADE_IDLE_RATES[i - 1]);
			assertTrue(UPGRADE_NAMES[i], UPGRADE_UNLOCK_TIERS[i] >= UPGRADE_UNLOCK_TIERS[i - 1]);
			assertTrue(UPGRADE_NAMES[i], UPGRADE_UNLOCK_TIERS[i] <= MAX_TIER);
		}

		assertEquals(upgrades, BUILDING_UPGRADE_NAMES.length);
		for (int b = 0; b < upgrades; b++)
		{
			assertEquals(UPGRADE_NAMES[b], b == 0 ? 0 : BUILDING_UPGRADES_PER_BUILDING, BUILDING_UPGRADE_NAMES[b].length);
		}
		assertEquals(BUILDING_UPGRADES_PER_BUILDING, BUILDING_UPGRADE_COST_FACTORS.length);
		assertTrue("fits the save's bitmask", upgrades * BUILDING_UPGRADES_PER_BUILDING <= 64);

		assertEquals(SYNERGY_NAMES.length, SYNERGY_COSTS.length);
		assertEquals(SYNERGY_NAMES.length, SYNERGY_SOURCES.length);
		assertEquals(SYNERGY_NAMES.length, SYNERGY_TARGETS.length);
		assertEquals(PERK_NAMES.length, PERK_DESCRIPTIONS.length);
		assertEquals(PERK_NAMES.length, PERK_REPEATABLE.length);
		assertEquals(RUNE_NAMES.length, PRESTIGE_LEVELS.length);
		assertTrue("each run must be harder than the last", ASCENSION_COST_FACTOR > ATTUNEMENT_MULTIPLIER);
	}

	// ---- Costs ----

	@Test
	public void xpForLevelMatchesTheRealOsrsTable()
	{
		assertEquals(0, xpForLevel(1), EXACT);
		assertEquals(83, xpForLevel(2), EXACT);
		assertEquals(13_034_431, xpForLevel(99), EXACT);
		assertEquals(188_884_740, xpForLevel(126), EXACT);
	}

	@Test
	public void prestigeCostsFollowTheDesignDocAndRiseEveryTier()
	{
		double previous = 0;
		for (int i = 0; i <= MAX_TIER; i++)
		{
			double cost = game.prestigeCost();
			assertEquals(Math.floor(xpForLevel(PRESTIGE_LEVELS[i]) * Math.pow(PRESTIGE_TIER_FACTOR, i)), cost, EXACT);
			assertTrue("tier " + i, cost > previous);
			previous = cost;
			prestigeOnce();
		}
		assertEquals("after ascending", xpForLevel(PRESTIGE_LEVELS[0]) * ASCENSION_COST_FACTOR, game.prestigeCost(), EXACT);
	}

	@Test
	public void thePrestigePreviewKnowsTheNextCostAndUnlock()
	{
		assertEquals(prestigeCost(1, 0), game.prestigeCostAfterNext(), EXACT);
		assertEquals(6, upgradeUnlockingAt(4)); // the Abyss runner arrives at Fire
		assertEquals(-1, upgradeUnlockingAt(5));
		assertEquals(-1, upgradeUnlockingAt(0));
		prestigeTo(MAX_TIER);
		assertEquals("ascension: Air of the next run", prestigeCost(0, 1), game.prestigeCostAfterNext(), EXACT);
	}

	// ---- Buying ----

	@Test
	public void upgradeCostGrowsFifteenPercentPerOwned()
	{
		assertEquals(50, game.upgradeCost(0), EXACT);
		game.gainPoints(50);
		assertEquals(1, game.buyUpgrade(0, 1));
		assertEquals(50 * 1.15, game.upgradeCost(0), EXACT);
		assertEquals(0, game.getPoints(), EXACT);
	}

	@Test
	public void cannotBuyWhatYouCannotAfford()
	{
		game.gainPoints(49);
		assertEquals(0, game.buyUpgrade(0, 1));
		assertFalse(game.buyPouch());
		assertFalse(game.buyDaeyalt());
		assertEquals(49, game.getPoints(), EXACT);
		assertEquals(0, game.getUpgradeCount(0));
	}

	@Test
	public void buyingSeveralStopsAtTheLimitOrWhenPointsRunOut()
	{
		// Enough for exactly three talismans: 50 + 57.5 + 66.125
		game.gainPoints(50 + 57.5 + 66.125 + 1);
		assertEquals(3, game.buyUpgrade(0, BULK_BUY_COUNT));
		assertEquals(3, game.getUpgradeCount(0));
		assertEquals(1, game.getPoints(), 1e-6);

		game.gainPoints(1e6);
		assertEquals(BULK_BUY_COUNT, game.buyUpgrade(1, BULK_BUY_COUNT));
		assertTrue(game.buyUpgrade(1, Integer.MAX_VALUE) > BULK_BUY_COUNT);
		assertTrue(game.getPoints() < game.upgradeCost(1));
	}

	@Test
	public void pouchesAreBoughtInOrderAndRunOut()
	{
		game.gainPoints(1e9);
		for (double cost : POUCH_COSTS)
		{
			assertFalse(game.hasAllPouches());
			assertEquals(cost, game.nextPouchCost(), EXACT);
			assertTrue(game.buyPouch());
		}
		assertTrue(game.hasAllPouches());
		assertFalse(game.buyPouch());
	}

	@Test
	public void bigBuildingsAreLockedUntilTheirRuneTier()
	{
		int abyssRunner = 6; // unlocks at Fire (tier 4)
		game.gainPoints(1e12);
		assertFalse(game.isUpgradeUnlocked(abyssRunner));
		assertEquals(abyssRunner, game.nextLockedUpgrade());
		assertEquals(0, game.buyUpgrade(abyssRunner, Integer.MAX_VALUE));
		assertEquals(1e12, game.getPoints(), EXACT);

		prestigeTo(UPGRADE_UNLOCK_TIERS[abyssRunner]);
		assertEquals(7, game.nextLockedUpgrade());
		own(abyssRunner, 1);

		prestigeTo(MAX_TIER);
		assertEquals("everything is unlocked", -1, game.nextLockedUpgrade());
		prestigeOnce();
		assertEquals("ascending locks it again", abyssRunner, game.nextLockedUpgrade());
	}

	// ---- Income ----

	@Test
	public void clickValueIsTalismansTimesPouchesTimesTier()
	{
		assertEquals(1, game.click(NOW).gained, EXACT);
		own(0, 2);
		assertEquals(3, game.pointsPerClick(NOW), EXACT);
		game.buyPouch();
		assertEquals(6, game.pointsPerClick(NOW), EXACT);
		// A prestige resets the talismans and pouch
		prestigeOnce();
		assertEquals(CLICK_TIER_BASE, game.pointsPerClick(NOW), EXACT);
	}

	@Test
	public void eachTierMultipliesBuildingsMoreThanClicks()
	{
		prestigeTo(2);
		own(5, 1); // one wicked hood: 150/s
		assertIdleIncome(150 * 1.5 * 1.5);
		assertEquals(1.25 * 1.25, game.pointsPerClick(NOW), EXACT);
		prestigeTo(MAX_TIER);
		assertTrue(game.tierMultiplier() > 10 * game.clickTierMultiplier());
	}

	@Test
	public void critsMultiplyTheClickByTenAndAreCounted()
	{
		random.nextDouble = 0.0; // below the 5% crit chance
		RuneClickerGame.Click click = game.click(NOW);
		assertTrue(click.crit);
		assertEquals(CRIT_MULTIPLIER, click.gained, EXACT);
		assertEquals(1, game.getCritCount());
		assertEquals(1, game.getTotalClicks());
		assertEquals(CRIT_MULTIPLIER, game.getPoints(), EXACT);
		assertEquals(CRIT_MULTIPLIER, game.getLifetimePoints(), EXACT);
	}

	@Test
	public void idleIncomeIsTheSumOfBuildings()
	{
		own(1, 2); // 0.5/s each
		own(2, 1); // 2/s
		own(5, 1); // 150/s
		assertIdleIncome(153);
	}

	@Test
	public void zmiFailsSomeSecondsUnlessPerfected()
	{
		own(ZMI_INDEX, 1);
		assertEquals(30 * 0.9, game.pointsPerSecondExpected(NOW), EXACT);
		assertEquals("a working second", 30, game.tick(NOW), EXACT);
		random.nextDouble = 0.0;
		assertEquals("a failing second", 0, game.tick(NOW), EXACT);

		ascendAndBuyPerk(PERK_PERFECT_ZMI);
		own(ZMI_INDEX, 1);
		assertIdleIncome(30);
	}

	@Test
	public void daeyaltDoublesIncomeThenGoesOnCooldown()
	{
		assertFalse("not owned yet", game.activateDaeyalt(NOW));
		game.gainPoints(DAEYALT_COST);
		assertTrue(game.buyDaeyalt());
		assertTrue(game.activateDaeyalt(NOW));

		long boostOver = NOW + DAEYALT_BOOST_SECONDS * 1000L;
		assertEquals(2, game.globalMultiplier(NOW), EXACT);
		assertEquals(2, game.globalMultiplier(boostOver - 1), EXACT);
		assertEquals(1, game.globalMultiplier(boostOver), EXACT);

		long cooldownOver = NOW + DAEYALT_COOLDOWN_SECONDS * 1000L;
		assertFalse(game.activateDaeyalt(cooldownOver - 1));
		assertTrue(game.activateDaeyalt(cooldownOver));
	}

	@Test
	public void eachAchievementAddsOnePercentAndIsNotSaved()
	{
		String withoutBonus = game.serialize();
		game.setAchievementBonusCount(10);
		assertEquals(withoutBonus, game.serialize());
		assertEquals(1.10, game.globalMultiplier(NOW), EXACT);
		assertEquals(1.10, game.pointsPerClick(NOW), EXACT);
		own(5, 1); // one wicked hood: 150/s
		assertIdleIncome(150 * 1.10);
	}

	// ---- Building upgrades ----

	@Test
	public void aBuildingUpgradeIsOfferedOnceEnoughAreOwned()
	{
		assertFalse("none owned yet", game.isBuildingUpgradeOffered(1, 0));
		own(1, 1);
		assertTrue(game.isBuildingUpgradeOffered(1, 0));
		assertFalse("needs 10 owned", game.isBuildingUpgradeOffered(1, 1));
		assertFalse(game.buyBuildingUpgrade(1, 1));
		own(1, 9);
		assertTrue(game.isBuildingUpgradeOffered(1, 1));
		own(0, 10);
		assertFalse("talismans have none", game.isBuildingUpgradeOffered(0, 0));
	}

	@Test
	public void aBuildingUpgradeDoublesThatBuildingOnly()
	{
		own(2, 1); // 2/s
		own(1, 10); // 0.5/s each
		assertIdleIncome(5 + 2);

		double before = game.getPoints();
		assertTrue(game.buyBuildingUpgrade(1, 0));
		assertEquals(before - UPGRADE_BASE_COSTS[1] * BUILDING_UPGRADE_COST_FACTORS[0], game.getPoints(), EXACT);
		assertTrue(game.buyBuildingUpgrade(1, 1));

		assertIdleIncome(5 * 4 + 2);
		assertEquals(2, game.ownedBuildingUpgrades(1));
		assertEquals(0, game.ownedBuildingUpgrades(2));
		assertFalse("one-off", game.buyBuildingUpgrade(1, 0));

		prestigeOnce();
		assertFalse("gone after a prestige", game.isBuildingUpgradeOwned(1, 0));
		assertEquals(0, game.ownedBuildingUpgradeCount());
	}

	@Test
	public void aBuildingUpgradeNeedsEnoughPoints()
	{
		game.gainPoints(UPGRADE_BASE_COSTS[1] + buildingUpgradeCost(1, 0) - 1);
		game.buyUpgrade(1, 1);
		assertFalse(game.buyBuildingUpgrade(1, 0));
		assertFalse(game.isBuildingUpgradeOwned(1, 0));
	}

	// ---- Synergies ----

	@Test
	public void aSynergyIsOnlyOfferedOnceItsTargetIsOwned()
	{
		game.gainPoints(1e9);
		assertFalse(game.isSynergyOffered(0));
		assertFalse(game.buySynergy(0));

		own(2, 1);
		assertTrue(game.isSynergyOffered(0));
		double before = game.getPoints();
		assertTrue(game.buySynergy(0));
		assertEquals(before - SYNERGY_COSTS[0], game.getPoints(), EXACT);
		assertFalse("one-off", game.buySynergy(0));
		assertEquals(1, game.ownedSynergyCount());

		prestigeOnce();
		assertFalse("gone after a prestige", game.isSynergyOwned(0));
		assertEquals(0, game.ownedSynergyCount());
	}

	@Test
	public void aSynergyNeedsEnoughPoints()
	{
		game.gainPoints(UPGRADE_BASE_COSTS[2] + SYNERGY_COSTS[0] - 1);
		game.buyUpgrade(2, 1);
		assertFalse(game.buySynergy(0));
		assertFalse(game.isSynergyOwned(0));
	}

	@Test
	public void aBuildingSynergyAddsTwoPercentPerSourceOwned()
	{
		own(1, 5); // 0.5/s each
		own(2, 1); // 2/s
		assertIdleIncome(2.5 + 2);
		game.buySynergy(0);
		assertEquals(1.10, game.synergyMultiplier(2), EXACT);
		assertEquals(1, game.synergyMultiplier(1), EXACT);
		assertIdleIncome(2.5 + 2 * 1.10);
	}

	@Test
	public void theClickSynergyAddsAShareOfBuildingIncomeToEachClick()
	{
		own(3, 4); // 8/s each
		assertTrue(game.buySynergy(SYNERGY_CLICK));
		assertEquals(1 + SYNERGY_CLICK_SHARE * 32, game.pointsPerClick(NOW), EXACT);
		assertIdleIncome(32);
	}

	@Test
	public void lateSynergiesWaitForTheirRuneTier()
	{
		// Synergy 4 targets the Abyss runner, which unlocks at Fire
		assertTrue(game.load("5|3|1.0E12|0|0|0|0,0,0,0,0,1,1,0,0,0|0.0|0|0|0|0|0|0|0|0"));
		assertFalse(game.isSynergyOffered(4));
		assertTrue(game.load("5|4|1.0E12|0|0|0|0,0,0,0,0,1,1,0,0,0|0.0|0|0|0|0|0|0|0|0"));
		assertTrue(game.buySynergy(4));
		assertEquals(1.02, game.synergyMultiplier(6), EXACT);
	}

	// ---- Golden and dark runes ----

	@Test
	public void goldenJackpotScalesWithIncomeAndHasAFloor()
	{
		assertEquals(500, game.catchGolden(NOW), EXACT);
		assertEquals(500, game.getPoints(), EXACT);
		assertEquals(1, game.getGoldenCaught());
		own(5, 1); // 150/s -> 300 s of it
		double before = game.getPoints();
		assertEquals(45_000, game.catchGolden(NOW), EXACT);
		assertEquals(before + 45_000, game.getPoints(), EXACT);
	}

	@Test
	public void goldenFrenzyMultipliesIncomeForThirtySeconds()
	{
		random.nextBoolean = false; // frenzy
		assertEquals(0, game.catchGolden(NOW), EXACT);
		assertEquals(FRENZY_MULTIPLIER, game.globalMultiplier(NOW), EXACT);
		assertEquals(1, game.globalMultiplier(NOW + FRENZY_SECONDS * 1000L), EXACT);
	}

	@Test
	public void goldenMagnetHalvesTheWait()
	{
		random.nextInt = 100;
		assertEquals(GOLDEN_MIN_WAIT_S + 100, game.nextGoldenWaitSeconds());
		ascendAndBuyPerk(PERK_GOLDEN_MAGNET);
		assertEquals((GOLDEN_MIN_WAIT_S + 100) / 2, game.nextGoldenWaitSeconds());
	}

	@Test
	public void aDarkRuneIsRolledOneTimeInFive()
	{
		random.nextDouble = DARK_CHANCE - 0.01;
		assertTrue(game.rollDarkRune());
		random.nextDouble = DARK_CHANCE;
		assertFalse(game.rollDarkRune());
	}

	@Test
	public void aDarkJackpotIsTwiceAGoldenOne()
	{
		random.nextDouble = 0.0;
		RuneClickerGame.DarkCatch caught = game.catchDark(NOW);
		assertEquals(DarkOutcome.JACKPOT, caught.outcome);
		assertEquals(500 * DARK_JACKPOT_FACTOR, caught.gained, EXACT);
		assertEquals(500 * DARK_JACKPOT_FACTOR, game.getPoints(), EXACT);
		assertEquals("not a golden rune", 0, game.getGoldenCaught());
	}

	@Test
	public void aDarkRuneCanStartAWrathFrenzy()
	{
		random.nextDouble = DARK_JACKPOT_CHANCE + 0.01;
		assertEquals(DarkOutcome.WRATH_FRENZY, game.catchDark(NOW).outcome);
		assertEquals(WRATH_FRENZY_MULTIPLIER, game.globalMultiplier(NOW), EXACT);
		assertEquals(1, game.globalMultiplier(NOW + WRATH_FRENZY_SECONDS * 1000L), EXACT);

		// A golden frenzy afterwards is the usual x7 again
		random.nextBoolean = false;
		game.catchGolden(NOW);
		assertEquals(FRENZY_MULTIPLIER, game.globalMultiplier(NOW), EXACT);
	}

	@Test
	public void aDarkRuneCanDrainIncomeUntilAPrestige()
	{
		assertEquals(DarkOutcome.DRAIN, game.catchDark(NOW).outcome);
		assertTrue(game.isDrainActive(NOW));
		assertEquals(DRAIN_MULTIPLIER, game.globalMultiplier(NOW), EXACT);
		assertEquals(DRAIN_MULTIPLIER, game.pointsPerClick(NOW), EXACT);
		assertEquals(1, game.globalMultiplier(NOW + DRAIN_SECONDS * 1000L), EXACT);
		prestigeOnce();
		assertFalse(game.isDrainActive(NOW));
	}

	// ---- Prestige and ascension ----

	@Test
	public void cannotPrestigeWithoutThePoints()
	{
		game.gainPoints(game.prestigeCost() - 1);
		assertFalse(game.canPrestige());
		assertFalse(game.prestige());
		assertEquals(0, game.getTier());
		assertEquals(0, game.getTotalPrestiges());
	}

	@Test
	public void prestigeResetsTheShopAndRaisesIncome()
	{
		own(0, 10);
		own(3, 10);
		game.buyPouch();
		game.buyDaeyalt();
		game.activateDaeyalt(NOW);
		double lifetime = game.getLifetimePoints();

		assertTrue(game.prestige());

		assertEquals(1, game.getTier());
		assertEquals(1, game.getTotalPrestiges());
		assertEquals(0, game.getPoints(), EXACT);
		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			assertEquals(0, game.getUpgradeCount(i));
		}
		assertEquals(0, game.getPouchLevel());
		assertFalse(game.isDaeyaltOwned());
		assertEquals("lifetime points survive", lifetime, game.getLifetimePoints(), EXACT);
		assertEquals("Daeyalt has ended", TIER_INCOME_BASE, game.globalMultiplier(NOW), EXACT);
	}

	@Test
	public void ascendingAtWrathGoesBackToAirWithARunespanPoint()
	{
		prestigeTo(MAX_TIER);
		assertTrue(game.isAscensionNext());
		prestigeOnce();
		assertEquals(0, game.getTier());
		assertEquals(1, game.getAscensions());
		assertEquals(1, game.unspentRunespanPoints());
		assertEquals(MAX_TIER + 1, game.getTotalPrestiges());
		assertEquals(1, game.globalMultiplier(NOW), EXACT);
	}

	@Test
	public void perksCostRunespanPointsAndOneOffsCannotBeRebought()
	{
		assertFalse("no points before ascending", game.buyPerk(PERK_ATTUNEMENT));
		ascendOnce();
		ascendAndBuyPerk(PERK_POUCH_KEEPER);
		assertTrue(game.isPerkMaxed(PERK_POUCH_KEEPER));
		assertFalse(game.buyPerk(PERK_POUCH_KEEPER));
		assertEquals(1, game.unspentRunespanPoints());
		assertTrue(game.buyPerk(PERK_ATTUNEMENT));
		assertFalse("out of points", game.buyPerk(PERK_ATTUNEMENT));
	}

	@Test
	public void attunementTriplesIncomeAndStacks()
	{
		ascendAndBuyPerk(PERK_ATTUNEMENT);
		ascendAndBuyPerk(PERK_ATTUNEMENT);
		assertEquals(9, game.globalMultiplier(NOW), EXACT);
	}

	@Test
	public void wizardFinixClicksOncePerSecondPerLevel()
	{
		ascendAndBuyPerk(PERK_AUTO_CLICK);
		ascendAndBuyPerk(PERK_AUTO_CLICK);
		assertIdleIncome(2 * game.pointsPerClick(NOW));
	}

	@Test
	public void pouchKeeperKeepsPouchesOnPrestigeButNotOnAscension()
	{
		ascendAndBuyPerk(PERK_POUCH_KEEPER);
		game.gainPoints(1e6);
		game.buyPouch();
		game.buyPouch();
		prestigeTo(MAX_TIER);
		assertEquals(2, game.getPouchLevel());
		prestigeOnce();
		assertEquals(0, game.getPouchLevel());
	}

	@Test
	public void guildRecordsKeepTheFirstTwoBuildingUpgradesOnPrestigeButNotOnAscension()
	{
		ascendAndBuyPerk(PERK_GUILD_RECORDS);
		game.gainPoints(1e12);
		own(1, 50);
		for (int k = 0; k < 4; k++)
		{
			assertTrue(game.buyBuildingUpgrade(1, k));
		}
		prestigeTo(MAX_TIER);
		assertTrue(game.isBuildingUpgradeOwned(1, 0));
		assertTrue(game.isBuildingUpgradeOwned(1, 1));
		assertEquals(2, game.ownedBuildingUpgradeCount());
		prestigeOnce();
		assertEquals(0, game.ownedBuildingUpgradeCount());
	}

	@Test
	public void headStartGivesTenOfTheFirstFiveBuildingsEveryTier()
	{
		ascendAndBuyPerk(PERK_HEAD_START);
		prestigeOnce();
		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			assertEquals(UPGRADE_NAMES[i], i >= 1 && i <= HEAD_START_BUILDINGS ? HEAD_START_COUNT : 0, game.getUpgradeCount(i));
		}
		assertEquals(0, game.getPoints(), EXACT);
	}

	// ---- Saving and loading ----

	@Test
	public void saveThenLoadGivesTheSameGame()
	{
		ascendAndBuyPerk(PERK_ATTUNEMENT);
		prestigeTo(MAX_TIER);
		game.gainPoints(1e15);
		own(0, 10);
		own(1, 1);
		own(2, 1);
		own(9, 1);
		game.buyPouch();
		game.buyDaeyalt();
		assertTrue(game.buySynergy(0));
		assertTrue(game.buySynergy(SYNERGY_CLICK));
		assertTrue(game.buyBuildingUpgrade(2, 0));
		assertTrue(game.buyBuildingUpgrade(9, 0)); // the highest building
		game.click(NOW);
		game.goldenAppeared();
		game.goldenAppeared();
		game.catchGolden(NOW);
		random.nextDouble = 0.0;
		game.click(NOW);

		RuneClickerGame loaded = saveAndLoad();
		assertEquals(MAX_TIER, loaded.getTier());
		assertEquals(game.getPoints(), loaded.getPoints(), EXACT);
		assertEquals(game.getLifetimePoints(), loaded.getLifetimePoints(), EXACT);
		assertEquals(1, loaded.getAscensions());
		assertEquals(2 * MAX_TIER + 1, loaded.getTotalPrestiges());
		assertEquals(1, loaded.getPouchLevel());
		assertTrue(loaded.isDaeyaltOwned());
		assertEquals(10, loaded.getUpgradeCount(0));
		assertEquals(1, loaded.getUpgradeCount(9));
		assertEquals(1, loaded.getPerkCount(PERK_ATTUNEMENT));
		assertEquals(2, loaded.getTotalClicks());
		assertEquals(2, loaded.getGoldenSeen());
		assertEquals(1, loaded.getGoldenCaught());
		assertEquals(1, loaded.getCritCount());
		assertTrue(loaded.isSynergyOwned(0));
		assertTrue(loaded.isSynergyOwned(SYNERGY_CLICK));
		assertFalse(loaded.isSynergyOwned(1));
		assertTrue(loaded.isBuildingUpgradeOwned(2, 0));
		assertTrue(loaded.isBuildingUpgradeOwned(9, 0));
		assertFalse(loaded.isBuildingUpgradeOwned(9, 1));
	}

	@Test
	public void hugePointTotalsSurviveASave()
	{
		game.gainPoints(1.5e40);
		assertEquals(1.5e40, saveAndLoad().getPoints(), 1e25);
	}

	@Test
	public void loadsVersion1Saves()
	{
		assertTrue(game.load("1|3|1234.5|0|2|1|4,5,0,0,0,0"));
		// Rewritten in today's format, with defaults for what v1 didn't have
		assertEquals("6|3|1234.5|0|2|1|4,5,0,0,0,0,0,0,0,0|1234.5|0|3|0|0,0,0,0,0,0,0|0|0|0|0|0", game.serialize());
	}

	@Test
	public void loadsVersion2To4Saves()
	{
		String v2 = "|1|10.0|1|0|0|1,2,3,4,5,6|999.0|42|16|0|1,0,0,0,1";
		String now = "6|1|10.0|1|0|0|1,2,3,4,5,6,0,0,0,0|999.0|42|16|0|1,0,0,0,1,0,0|";
		assertTrue(game.load("2" + v2));
		assertEquals(now + "0|0|0|0|0", game.serialize());
		assertTrue("golden runes", game.load("3" + v2 + "|7|5"));
		assertEquals(now + "7|5|0|0|0", game.serialize());
		assertTrue("crits", game.load("4" + v2 + "|7|5|3"));
		assertEquals(now + "7|5|3|0|0", game.serialize());
	}

	@Test
	public void version5SavesKeepTheirMilestoneDoublings()
	{
		// v5 doubled a building for free at 10 / 25 / 50 / 100 owned. Loading
		// one grants the matching upgrades so income doesn't drop.
		assertTrue(game.load("5|2|500.0|0|0|0|0,9,10,25,100,0,0,0,0,0|900.0|5|2|0|0,0,0,0,0|0|0|0|2"));
		assertEquals(500.0, game.getPoints(), EXACT);
		assertFalse(game.isSynergyOwned(0));
		assertTrue(game.isSynergyOwned(1));
		assertEquals(0, game.ownedBuildingUpgrades(1)); // 9 owned
		assertEquals(1, game.ownedBuildingUpgrades(2)); // 10
		assertEquals(2, game.ownedBuildingUpgrades(3)); // 25
		assertEquals(4, game.ownedBuildingUpgrades(4)); // 100
		assertFalse("the new 1-owned upgrade is not free", game.isBuildingUpgradeOwned(2, 0));
		assertTrue(game.isBuildingUpgradeOwned(4, 4));
		// Pure essence miners still earn what they did: 10 x 2/s x2
		assertEquals(40, game.buildingRate(2), EXACT);
	}

	@Test
	public void earlyVersion6SavesHaveTheNewPerksUnowned()
	{
		// They saved five perk counts; the two added since default to 0
		assertTrue(game.load("6|2|500.0|3|0|0|0,0,0,0,0,0,0,0,0,0|900.0|5|2|0|1,0,0,0,2|0|0|0|0|0"));
		assertEquals(2, game.getPerkCount(PERK_ATTUNEMENT));
		assertEquals(0, game.getPerkCount(PERK_GUILD_RECORDS));
		assertEquals(0, game.getPerkCount(PERK_HEAD_START));
		assertEquals(0, game.unspentRunespanPoints());
	}

	@Test
	public void corruptSavesStartFreshInsteadOfCrashing()
	{
		String fresh = game.serialize();
		for (String bad : new String[]{"", "garbage", "4|x|1.0", "4|1|2.0|0|0|0",
			"4|1|abc|0|0|0|0,0,0,0,0,0|0|0|0|0|0|0|0|0", "4|1|2.0|0|0|0|0|0|0|0|x|0|0|0|0"})
		{
			game.gainPoints(100);
			assertFalse(bad, game.load(bad));
			assertFalse(bad, game.hasProgress());
			assertEquals(bad, fresh, game.serialize());
		}
	}

	@Test
	public void resetWipesEverythingButCanStartWithPoints()
	{
		String fresh = game.serialize();
		ascendAndBuyPerk(PERK_ATTUNEMENT);
		game.click(NOW);
		game.catchDark(NOW);
		assertTrue(game.hasProgress());

		game.reset(0);
		assertFalse(game.hasProgress());
		assertFalse(game.isDrainActive(NOW));
		assertEquals(fresh, game.serialize());

		game.reset(250); // an old cookie count
		assertEquals(250, game.getPoints(), EXACT);
		assertEquals(250, game.getLifetimePoints(), EXACT);
		assertTrue(game.hasProgress());
	}
}
