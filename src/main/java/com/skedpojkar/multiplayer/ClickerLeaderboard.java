package com.skedpojkar.multiplayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Value;

/**
 * The party's Runeclicker standings: the latest score each party member sent,
 * ranked by lifetime points. Scores nobody has refreshed for a while (that
 * member logged out, left, or turned sharing off) drop off the board.
 *
 * No RuneLite or Swing in here, so it can be unit-tested; time is passed in.
 * Not thread-safe: the caller holds a lock.
 */
public final class ClickerLeaderboard
{
	/** A score counts as current for this long after it was received. */
	public static final long STALE_AFTER_MS = 3 * 60_000L;

	/** One member's score as shared over the party. */
	@Value
	public static class Score
	{
		long memberId;
		double lifetimePoints;
		int tier;
		int ascensions;
		long receivedAtMs;
	}

	private final Map<Long, Score> scores = new HashMap<>();

	/** Records a member's latest score, replacing any older one. */
	public void update(long memberId, double lifetimePoints, int tier, int ascensions, long nowMs)
	{
		if (Double.isNaN(lifetimePoints) || lifetimePoints < 0)
		{
			return;
		}
		scores.put(memberId, new Score(memberId, lifetimePoints, tier, ascensions, nowMs));
	}

	public void remove(long memberId)
	{
		scores.remove(memberId);
	}

	public void clear()
	{
		scores.clear();
	}

	/** Current scores, best first. Ties keep a stable order by member id. */
	public List<Score> ranking(long nowMs)
	{
		List<Score> current = new ArrayList<>();
		for (Score score : scores.values())
		{
			if (nowMs - score.getReceivedAtMs() <= STALE_AFTER_MS)
			{
				current.add(score);
			}
		}
		current.sort(Comparator.comparingDouble(Score::getLifetimePoints).reversed()
			.thenComparingLong(Score::getMemberId));
		return current;
	}

	/** Whether this member is first on a board of at least two current players. */
	public boolean isLeader(long memberId, long nowMs)
	{
		List<Score> ranking = ranking(nowMs);
		return ranking.size() >= 2 && ranking.get(0).getMemberId() == memberId
			&& ranking.get(0).getLifetimePoints() > ranking.get(1).getLifetimePoints();
	}
}
