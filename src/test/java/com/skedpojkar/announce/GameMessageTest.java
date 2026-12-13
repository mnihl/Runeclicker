package com.skedpojkar.announce;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Messages as the plugin sees them: colour tags already removed. */
public class GameMessageTest
{
	@Test
	public void sepulchreAndGauntletStillMatch()
	{
		assertEquals(GameMessage.SEPULCHRE_FLOOR_5,
			GameMessage.classify("You have completed Floor 5 of the Hallowed Sepulchre! Total completion time: 5:12."));
		assertEquals(GameMessage.CORRUPTED_GAUNTLET,
			GameMessage.classify("Corrupted challenge duration: 7:45. Personal best: 6:58."));
	}

	@Test
	public void collectionLogSlot()
	{
		assertEquals(GameMessage.COLLECTION_LOG,
			GameMessage.classify("New item added to your collection log: Abyssal whip"));
	}

	@Test
	public void questComplete()
	{
		assertEquals(GameMessage.QUEST_COMPLETE,
			GameMessage.classify("Congratulations, you've completed a quest: Cook's Assistant"));
	}

	@Test
	public void combatTaskWithAndWithoutItsIdPrefix()
	{
		assertEquals(GameMessage.COMBAT_TASK,
			GameMessage.classify("Congratulations, you've completed an easy combat task: Noxious Foe (1 point)."));
		assertEquals(GameMessage.COMBAT_TASK,
			GameMessage.classify("CA_ID:42|Congratulations, you've completed a hard combat task: Whack-a-Mole (3 points)."));
	}

	@Test
	public void leaguesTasksAreNotCombatTasks()
	{
		assertEquals(GameMessage.OTHER,
			GameMessage.classify("Congratulations, you've completed an easy task: Open the Leagues Menu."));
	}

	@Test
	public void everyPetVariant()
	{
		assertEquals(GameMessage.PET, GameMessage.classify("You have a funny feeling like you're being followed."));
		assertEquals(GameMessage.PET, GameMessage.classify("You feel something weird sneaking into your backpack."));
		assertEquals(GameMessage.PET, GameMessage.classify("You have a funny feeling like you would have been followed..."));
	}

	@Test
	public void ordinaryMessagesAreIgnored()
	{
		assertEquals(GameMessage.OTHER, GameMessage.classify("Welcome to Old School RuneScape."));
		assertEquals(GameMessage.OTHER, GameMessage.classify("You feel something weird."));
		assertEquals(GameMessage.OTHER, GameMessage.classify(""));
	}
}
