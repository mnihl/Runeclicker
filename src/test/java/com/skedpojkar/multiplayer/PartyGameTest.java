package com.skedpojkar.multiplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PartyGameTest
{
	private static final long ALICE = 11;
	private static final long BOB = 22;
	private static final long CAROL = 33;

	@Test
	public void firstMoverIsXAndNextDifferentMoverIsO()
	{
		PartyGame game = new PartyGame();
		assertTrue(game.applyMove(BOB, 4));
		assertEquals("X", game.symbolOf(BOB));
		assertTrue(game.applyMove(ALICE, 0));
		assertEquals("O", game.symbolOf(ALICE));
	}

	@Test
	public void xCannotAlsoTakeO()
	{
		PartyGame game = new PartyGame();
		assertTrue(game.applyMove(ALICE, 0));
		assertFalse(game.applyMove(ALICE, 1));
		assertEquals("X........", game.boardText());
	}

	@Test
	public void aThirdMemberOnlyWatches()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		game.applyMove(BOB, 1);
		assertFalse(game.canMove(CAROL));
		assertFalse(game.applyMove(CAROL, 2));
		assertNull(game.symbolOf(CAROL));
		assertTrue(game.applyMove(ALICE, 2));
	}

	@Test
	public void playersMoveOnlyOnTheirTurn()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		game.applyMove(BOB, 1);
		assertFalse(game.canMove(BOB));
		assertFalse(game.applyMove(BOB, 2));
		assertTrue(game.canMove(ALICE));
	}

	@Test
	public void beforeTheFirstMoveAnyoneCanMove()
	{
		PartyGame game = new PartyGame();
		assertTrue(game.canMove(ALICE));
		assertTrue(game.canMove(CAROL));
		assertFalse(game.canMove(PartyGame.NO_PLAYER));
	}

	@Test
	public void occupiedOrOutOfRangeCellsAreRejected()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		assertFalse(game.applyMove(BOB, 0));
		assertFalse(game.applyMove(BOB, -1));
		assertFalse(game.applyMove(BOB, 9));
		assertEquals(PartyGame.NO_PLAYER, game.getOPlayer());
	}

	@Test
	public void noMovesAfterAWin()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		game.applyMove(BOB, 3);
		game.applyMove(ALICE, 1);
		game.applyMove(BOB, 4);
		game.applyMove(ALICE, 2);
		assertEquals("X", game.getWinner());
		assertFalse(game.canMove(BOB));
		assertFalse(game.applyMove(BOB, 5));
	}

	@Test
	public void resetFreesTheSeats()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		game.applyMove(BOB, 1);
		game.reset();
		assertFalse(game.hasMoves());
		assertTrue(game.applyMove(CAROL, 4));
		assertEquals("X", game.symbolOf(CAROL));
		assertNull(game.symbolOf(ALICE));
	}

	@Test
	public void aPlayerLeavingEndsTheGameButAWatcherDoesNot()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		game.applyMove(BOB, 1);
		assertFalse(game.playerLeft(CAROL));
		assertTrue(game.hasMoves());
		assertTrue(game.playerLeft(BOB));
		assertFalse(game.hasMoves());
		assertEquals(PartyGame.NO_PLAYER, game.getXPlayer());
	}

	@Test
	public void aLateJoinerAdoptsTheSyncedGame()
	{
		PartyGame host = new PartyGame();
		host.applyMove(ALICE, 0);
		host.applyMove(BOB, 4);

		PartyGame joiner = new PartyGame();
		assertTrue(joiner.adoptSync(host.boardText(), host.getXPlayer(), host.getOPlayer()));
		assertEquals("X...O....", joiner.boardText());
		assertEquals("X", joiner.symbolOf(ALICE));
		assertEquals("O", joiner.symbolOf(BOB));
		assertTrue(joiner.canMove(ALICE));
		assertFalse(joiner.canMove(CAROL));
	}

	@Test
	public void aSyncThatIsNotFurtherAlongIsIgnored()
	{
		PartyGame game = new PartyGame();
		game.applyMove(ALICE, 0);
		game.applyMove(BOB, 4);
		assertFalse(game.adoptSync("X........", ALICE, PartyGame.NO_PLAYER));
		assertFalse(game.adoptSync(".........", PartyGame.NO_PLAYER, PartyGame.NO_PLAYER));
		assertEquals("X...O....", game.boardText());
	}

	@Test
	public void aMalformedSyncIsIgnored()
	{
		PartyGame game = new PartyGame();
		assertFalse(game.adoptSync(null, ALICE, BOB));
		assertFalse(game.adoptSync("XO", ALICE, BOB));
		assertFalse(game.adoptSync("X?.......", ALICE, BOB));
		assertFalse(game.hasMoves());
	}

	@Test
	public void boardTextRoundTrips()
	{
		String[] parsed = PartyGame.parseBoard("XO.OX...X");
		assertEquals("X", parsed[0]);
		assertEquals("O", parsed[1]);
		assertNull(parsed[2]);
	}
}
