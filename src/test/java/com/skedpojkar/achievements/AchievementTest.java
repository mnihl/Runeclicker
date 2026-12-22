package com.skedpojkar.achievements;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

/** Sanity checks on the achievement list itself. */
public class AchievementTest
{
	@Test
	public void displayNamesAreUnique()
	{
		Set<String> names = new HashSet<>();
		for (Achievement a : Achievement.values())
		{
			assertTrue("duplicate name: " + a.getDisplayName(), names.add(a.getDisplayName()));
		}
	}

	@Test
	public void retiredAndPartyUnlocksNeverIncreaseIncome()
	{
		Set<String> ids = Set.of("FIRST_PRESTIGE", "GOLDEN_10", "PARTY_CHAMPION",
			"TOLL_DODGER", "TACTICIAN", "SCHOLAR", "UNDEFEATED");
		assertEquals(2, Achievement.bonusCount(ids));
	}

	@Test
	public void allOriginalRuneclickerUnlocksStillCount()
	{
		Set<String> ids = Set.of("POINTS_10K", "POINTS_1M", "POINTS_1B", "POINTS_1T", "CLICKS_1K",
			"FIRST_PRESTIGE", "NATURE_TIER", "WRATH_TIER", "FIRST_ASCENSION", "GOLDEN_10", "GOLDEN_50",
			"BUTTERFINGERS", "CRIT_100", "MAXED_POUCHES", "BIG_SPENDER", "FULLY_ATTUNED", "DARK_GAMBLER");
		assertEquals(17, Achievement.bonusCount(ids));
		assertEquals(Achievement.PARTY_CHAMPION, Achievement.valueOf("PARTY_CHAMPION"));
	}
}
