package com.skedpojkar.multiplayer;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.Value;

/**
 * The party's Runeclicker standings: the latest score each party member sent,
 * ranked by lifetime points. Scores nobody has refreshed for a while (that
 * member logged out, left, or turned sharing off) drop off the board.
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
	public synchronized void update(long memberId, double lifetimePoints, int tier, int ascensions, long nowMs)
	{
		if (lifetimePoints >= 0) // false for NaN too
		{
			scores.put(memberId, new Score(memberId, lifetimePoints, tier, ascensions, nowMs));
		}
	}

	public synchronized void remove(long memberId)
	{
		scores.remove(memberId);
	}

	public synchronized void clear()
	{
		scores.clear();
	}

	/** Current scores, best first. Ties keep a stable order by member id. */
	public synchronized List<Score> ranking(long nowMs)
	{
		return scores.values().stream()
			.filter(score -> nowMs - score.getReceivedAtMs() <= STALE_AFTER_MS)
			.sorted(Comparator.comparingDouble(Score::getLifetimePoints).reversed()
				.thenComparingLong(Score::getMemberId))
			.collect(Collectors.toList());
	}

	/** Whether this member is first on a board of at least two current players. */
	public boolean isLeader(long memberId, long nowMs)
	{
		List<Score> ranking = ranking(nowMs);
		return ranking.size() >= 2 && ranking.get(0).getMemberId() == memberId
			&& ranking.get(0).getLifetimePoints() > ranking.get(1).getLifetimePoints();
	}
}
