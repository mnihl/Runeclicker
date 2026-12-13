package com.skedpojkar.achievements;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Every achievement in the plugin. Secret ones display as "???" until earned.
 * The enum name is the persisted id — rename entries and everyone loses them.
 */
@Getter
public enum Achievement
{
	POINTS_10K(Group.RUNECLICKER, "Pocket change", "Earn 10,000 lifetime Runeclicker points", false),
	POINTS_1M(Group.RUNECLICKER, "Point millionaire", "Earn 1,000,000 lifetime points", false),
	POINTS_1B(Group.RUNECLICKER, "Billionaire boys club", "Earn 1,000,000,000 lifetime points", false),
	POINTS_1T(Group.RUNECLICKER, "Trillion? In this economy?", "Earn 1,000,000,000,000 lifetime points", false),
	CLICKS_1K(Group.RUNECLICKER, "Carpal crafter", "Click the rune 1,000 times", false),
	FIRST_PRESTIGE(Group.RUNECLICKER, "New rune, who dis", "Prestige for the first time", false),
	NATURE_TIER(Group.RUNECLICKER, "Profit at last", "Reach Nature runes", false),
	WRATH_TIER(Group.RUNECLICKER, "The end of the ladder", "Reach Wrath runes", false),
	FIRST_ASCENSION(Group.RUNECLICKER, "Runespan ascendant", "Ascend the Runespan", false),
	GOLDEN_10(Group.RUNECLICKER, "Golden collector", "Catch 10 golden runes", false),
	GOLDEN_50(Group.RUNECLICKER, "Golden hoarder", "Catch 50 golden runes", false),
	BUTTERFINGERS(Group.RUNECLICKER, "Butterfingers", "Let 10 golden runes slip away", false),
	CRIT_100(Group.RUNECLICKER, "Critical mass", "Land 100 critical clicks", false),
	MAXED_POUCHES(Group.RUNECLICKER, "Bottomless pockets", "Own every pouch at once", false),
	BIG_SPENDER(Group.RUNECLICKER, "Big spender", "Own 50 of a single upgrade", false),
	FULLY_ATTUNED(Group.RUNECLICKER, "Fully attuned", "Buy Runespan attunement three times", false),
	DARK_GAMBLER(Group.RUNECLICKER, "Abyssal gambler", "Take a chance on a dark rune", false),

	TOLL_DODGER(Group.IN_GAME, "Toll dodger", "Pass the Al Kharid gate 10 times", false, 10),
	FLOOR_5_ENJOYER(Group.IN_GAME, "Floor 5 enjoyer", "Complete floor 5 of the Hallowed Sepulchre", false),
	CORRUPTED(Group.IN_GAME, "Corrupted", "Complete the Corrupted Gauntlet", false),
	PVP_MENACE(Group.IN_GAME, "PvP menace", "Defeat 10 players", false, 10),
	WHIFF_MASTER(Group.IN_GAME, "Whiff master", "Hit 25 zeroes on other players", false, 25),
	HOMEOWNERS_SHAME(Group.IN_GAME, "Homeowner's shame", "Get judged for your house amenities", false),
	BROKIE_CERTIFIED(Group.IN_GAME, "Brokie certified", "Receive the low bank value warning", false),
	THE_SEQUENCE(Group.IN_GAME, "The sequence", "You know what you did", true),
	COLLECTOR(Group.IN_GAME, "Collector", "Fill 10 new collection log slots", false, 10),
	QUESTER(Group.IN_GAME, "Quest cape when?", "Complete 5 quests", false, 5),
	TASKMASTER(Group.IN_GAME, "Taskmaster", "Complete 10 combat achievement tasks", false, 10),
	FUNNY_FEELING(Group.IN_GAME, "Funny feeling", "Get a pet drop", false),
	TACTICIAN(Group.SIDE_PANEL, "Tactician", "Beat the tic-tac-toe AI", false),
	UNDEFEATED(Group.SIDE_PANEL, "Undefeated", "Win 5 party tic-tac-toe games", false, 5),
	PARTY_CHAMPION(Group.SIDE_PANEL, "Party champion", "Top the party Runeclicker leaderboard (2+ players)", false),
	SCHOLAR(Group.SIDE_PANEL, "Scholar", "Read 50 facts", false, 50);

	/** Where an achievement is earned, used to group the achievements tab. */
	@Getter
	@RequiredArgsConstructor
	public enum Group
	{
		RUNECLICKER("Runeclicker"),
		IN_GAME("In-game"),
		SIDE_PANEL("Side-panel games");

		private final String title;
	}

	private final Group group;
	private final String displayName;
	private final String description;
	private final boolean secret;
	/** How many times it must happen before it unlocks; 1 for one-off achievements. */
	private final int needed;

	Achievement(Group group, String displayName, String description, boolean secret)
	{
		this(group, displayName, description, secret, 1);
	}

	Achievement(Group group, String displayName, String description, boolean secret, int needed)
	{
		this.group = group;
		this.displayName = displayName;
		this.description = description;
		this.secret = secret;
		this.needed = needed;
	}

	/** Whether this achievement counts occurrences (and so has progress to show). */
	public boolean isCounted()
	{
		return needed > 1;
	}
}
