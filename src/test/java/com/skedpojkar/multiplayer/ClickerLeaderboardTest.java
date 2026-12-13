package com.skedpojkar.multiplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class ClickerLeaderboardTest
{
	private static final long ALICE = 11;
	private static final long BOB = 22;
	private static final long CAROL = 33;
	private static final long NOW = 1_000_000L;

	@Test
	public void rankedByLifetimePointsBestFirst()
	{
		ClickerLeaderboard board = new ClickerLeaderboard();
		board.update(ALICE, 500, 2, 0, NOW);
		board.update(BOB, 9_000, 5, 0, NOW);
		board.update(CAROL, 1e15, 14, 1, NOW);

		List<ClickerLeaderboard.Score> ranking = board.ranking(NOW);
		assertEquals(CAROL, ranking.get(0).getMemberId());
		assertEquals(BOB, ranking.get(1).getMemberId());
		assertEquals(ALICE, ranking.get(2).getMemberId());
	}

	@Test
	public void aNewerScoreReplacesTheOldOne()
	{
		ClickerLeaderboard board = new ClickerLeaderboard();
		board.update(ALICE, 500, 2, 0, NOW);
		board.update(ALICE, 800, 3, 0, NOW + 30_000);
		List<ClickerLeaderboard.Score> ranking = board.ranking(NOW + 30_000);
		assertEquals(1, ranking.size());
		assertEquals(800, ranking.get(0).getLifetimePoints(), 0);
		assertEquals(3, ranking.get(0).getTier());
	}

	@Test
	public void staleScoresDropOff()
	{
		ClickerLeaderboard board = new ClickerLeaderboard();
		board.update(ALICE, 500, 2, 0, NOW);
		assertEquals(1, board.ranking(NOW + ClickerLeaderboard.STALE_AFTER_MS).size());
		assertEquals(0, board.ranking(NOW + ClickerLeaderboard.STALE_AFTER_MS + 1).size());
	}

	@Test
	public void removedAndClearedMembersAreGone()
	{
		ClickerLeaderboard board = new ClickerLeaderboard();
		board.update(ALICE, 500, 2, 0, NOW);
		board.update(BOB, 600, 2, 0, NOW);
		board.remove(ALICE);
		assertEquals(1, board.ranking(NOW).size());
		board.clear();
		assertTrue(board.ranking(NOW).isEmpty());
	}

	@Test
	public void leaderNeedsARivalAndAClearLead()
	{
		ClickerLeaderboard board = new ClickerLeaderboard();
		board.update(ALICE, 500, 2, 0, NOW);
		assertFalse("alone on the board", board.isLeader(ALICE, NOW));

		board.update(BOB, 500, 2, 0, NOW);
		assertFalse("tied", board.isLeader(ALICE, NOW));

		board.update(BOB, 400, 2, 0, NOW);
		assertTrue(board.isLeader(ALICE, NOW));
		assertFalse(board.isLeader(BOB, NOW));
	}

	@Test
	public void nonsenseScoresAreIgnored()
	{
		ClickerLeaderboard board = new ClickerLeaderboard();
		board.update(ALICE, Double.NaN, 2, 0, NOW);
		board.update(BOB, -5, 2, 0, NOW);
		assertTrue(board.ranking(NOW).isEmpty());
	}
}
