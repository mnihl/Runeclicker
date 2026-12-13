package com.skedpojkar.announce;

import java.util.regex.Pattern;

/**
 * The game messages (about your own character) the plugin reacts to, matched
 * by wording. Fed the message with colour tags already removed; no RuneLite
 * types, so it can be unit-tested.
 */
public enum GameMessage
{
	SEPULCHRE_FLOOR_5,
	CORRUPTED_GAUNTLET,
	COLLECTION_LOG,
	QUEST_COMPLETE,
	COMBAT_TASK,
	PET,
	OTHER;

	// Wordings confirmed in-game 2026-07-11
	static final String SEPULCHRE_FLOOR_5_PREFIX = "You have completed Floor 5 of the Hallowed Sepulchre";
	static final String GAUNTLET_PREFIX = "Corrupted challenge duration";

	// The same wordings other Plugin Hub plugins match (checked against
	// C Engineer: Completed, 2026-12). Not yet seen in a live client here.
	static final String COLLECTION_LOG_PREFIX = "New item added to your collection log:";
	static final String QUEST_PREFIX = "Congratulations, you've completed a quest:";
	// Combat task messages can arrive with a "CA_ID:<number>|" prefix
	static final Pattern COMBAT_TASK_PATTERN =
		Pattern.compile("(?:CA_ID:\\d+\\|)?Congratulations, you've completed an? \\w+ combat task:.*");

	// Pet messages per the OSRS wiki's Pet page (2026-12): a new pet that
	// follows you, one that goes to your backpack because a follower is out,
	// and a duplicate of a pet you already own. Not yet seen in a live client.
	static final String PET_FOLLOWING = "You have a funny feeling like you're being followed";
	static final String PET_BACKPACK = "You feel something weird sneaking into your backpack";
	static final String PET_DUPLICATE = "You have a funny feeling like you would have been followed";

	/** Works out which kind of game message this is. */
	public static GameMessage classify(String message)
	{
		if (message.startsWith(SEPULCHRE_FLOOR_5_PREFIX))
		{
			return SEPULCHRE_FLOOR_5;
		}
		if (message.startsWith(GAUNTLET_PREFIX))
		{
			return CORRUPTED_GAUNTLET;
		}
		if (message.startsWith(COLLECTION_LOG_PREFIX))
		{
			return COLLECTION_LOG;
		}
		if (message.startsWith(QUEST_PREFIX))
		{
			return QUEST_COMPLETE;
		}
		if (COMBAT_TASK_PATTERN.matcher(message).matches())
		{
			return COMBAT_TASK;
		}
		if (message.startsWith(PET_FOLLOWING) || message.startsWith(PET_BACKPACK)
			|| message.startsWith(PET_DUPLICATE))
		{
			return PET;
		}
		return OTHER;
	}
}
