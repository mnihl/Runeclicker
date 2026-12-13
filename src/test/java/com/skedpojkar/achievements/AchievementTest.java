package com.skedpojkar.achievements;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
	public void countedAchievementsNameTheirTargetInTheDescription()
	{
		for (Achievement a : Achievement.values())
		{
			assertTrue(a.name(), a.getNeeded() >= 1);
			if (a.isCounted())
			{
				assertTrue(a.name() + ": " + a.getDescription(),
					a.getDescription().contains(String.valueOf(a.getNeeded())));
			}
		}
	}

	@Test
	public void oneOffAchievementsAreNotCounted()
	{
		assertFalse(Achievement.FUNNY_FEELING.isCounted());
		assertEquals(1, Achievement.FIRST_PRESTIGE.getNeeded());
		assertEquals(10, Achievement.TOLL_DODGER.getNeeded());
	}
}
