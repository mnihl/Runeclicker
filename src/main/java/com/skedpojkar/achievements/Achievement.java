package com.skedpojkar.achievements;

import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Enum names are saved per character. Keep them stable across releases. */
@Getter
@RequiredArgsConstructor
public enum Achievement
{
	POINTS_10K("Pocket change", "Earn 10,000 lifetime Runeclicker points"),
	POINTS_1M("Point millionaire", "Earn 1,000,000 lifetime points"),
	POINTS_1B("Billionaire boys club", "Earn 1,000,000,000 lifetime points"),
	POINTS_1T("Trillion? In this economy?", "Earn 1,000,000,000,000 lifetime points"),
	CLICKS_1K("Carpal crafter", "Click the rune 1,000 times"),
	FIRST_PRESTIGE("New rune, who dis", "Prestige for the first time"),
	NATURE_TIER("Profit at last", "Reach Nature runes"),
	WRATH_TIER("The end of the ladder", "Reach Wrath runes"),
	FIRST_ASCENSION("Runespan ascendant", "Ascend the Runespan"),
	GOLDEN_10("Golden collector", "Catch 10 golden runes"),
	GOLDEN_50("Golden hoarder", "Catch 50 golden runes"),
	BUTTERFINGERS("Butterfingers", "Let 10 golden runes slip away"),
	CRIT_100("Critical mass", "Land 100 critical clicks"),
	MAXED_POUCHES("Bottomless pockets", "Own every pouch at once"),
	BIG_SPENDER("Big spender", "Own 50 of a single upgrade"),
	FULLY_ATTUNED("Fully attuned", "Buy Runespan attunement three times"),
	DARK_GAMBLER("Abyssal gambler", "Take a chance on a dark rune"),
	PARTY_CHAMPION("Party champion", "Lead the party leaderboard outright with at least two players");

	private final String displayName;
	private final String description;

	/** Only current solo achievements affect income. Older saves can also contain retired IDs. */
	public static int bonusCount(Set<String> unlocked)
	{
		int count = 0;
		for (Achievement achievement : values())
		{
			if (achievement != PARTY_CHAMPION && unlocked.contains(achievement.name()))
			{
				count++;
			}
		}
		return count;
	}
}
