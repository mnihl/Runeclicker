package com.skedpojkar.multiplayer;

import com.skedpojkar.RuneClickerConfig;
import com.skedpojkar.achievements.Achievement;
import com.skedpojkar.achievements.AchievementManager;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.Setter;
import lombok.Value;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.PartyChanged;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.party.events.UserJoin;
import net.runelite.client.party.events.UserPart;

/**
 * The party Runeclicker leaderboard: sends our score to the party (when the
 * "Share Runeclicker score" setting is on) and collects everyone's into a
 * {@link ClickerLeaderboard}, which holds the ranking rules.
 *
 * The clicker panel calls {@link #publish} every so often while you're logged
 * in; when someone joins the party we send our latest score straight away.
 */
@Singleton
public class PartyLeaderboard
{
	/** One row of the board as the panel shows it. */
	@Value
	public static class Row
	{
		int rank;
		String name;
		double lifetimePoints;
		int tier;
		int ascensions;
		boolean you;
	}

	private final PartyService partyService;
	private final RuneClickerConfig config;
	private final AchievementManager achievements;
	private final ClickerLeaderboard board = new ClickerLeaderboard();

	/** Our latest score, resent to members who join; null until the clicker publishes one. */
	private PartyClickerScore latest;

	/** Invoked on the Swing thread whenever the board changes. */
	@Setter
	private Runnable listener;

	@Inject
	public PartyLeaderboard(PartyService partyService, RuneClickerConfig config, AchievementManager achievements)
	{
		this.partyService = partyService;
		this.config = config;
		this.achievements = achievements;
	}

	/** Shares our current Runeclicker score with the party, if sharing is on and we're in one. */
	public void publish(double lifetimePoints, int tier, int ascensions)
	{
		PartyClickerScore score = new PartyClickerScore(lifetimePoints, tier, ascensions);
		synchronized (board)
		{
			latest = score;
		}
		send(score);
	}

	/** Stops sharing (e.g. on logout); our row drops off once it goes stale. */
	public void stopPublishing()
	{
		synchronized (board)
		{
			latest = null;
		}
	}

	public boolean isInParty()
	{
		return partyService.isInParty();
	}

	/** The current board, best first, with display names resolved. Empty when not in a party. */
	public List<Row> getRows()
	{
		List<Row> rows = new ArrayList<>();
		if (!partyService.isInParty())
		{
			return rows;
		}
		PartyMember local = partyService.getLocalMember();
		List<ClickerLeaderboard.Score> ranking;
		synchronized (board)
		{
			ranking = board.ranking(System.currentTimeMillis());
		}
		int rank = 0;
		for (ClickerLeaderboard.Score score : ranking)
		{
			PartyMember member = partyService.getMemberById(score.getMemberId());
			if (member == null)
			{
				continue;
			}
			rows.add(new Row(++rank, member.getDisplayName(), score.getLifetimePoints(),
				score.getTier(), score.getAscensions(), local != null && score.getMemberId() == local.getMemberId()));
		}
		return rows;
	}

	@Subscribe
	public void onPartyClickerScore(PartyClickerScore message)
	{
		long now = System.currentTimeMillis();
		PartyMember local = partyService.getLocalMember();
		boolean leader;
		synchronized (board)
		{
			board.update(message.getMemberId(), message.getLifetimePoints(),
				message.getTier(), message.getAscensions(), now);
			leader = local != null && board.isLeader(local.getMemberId(), now);
		}
		if (leader)
		{
			achievements.unlock(Achievement.PARTY_CHAMPION);
		}
		notifyChanged();
	}

	/** Someone joined: send them our score so the board fills in straight away. */
	@Subscribe
	public void onUserJoin(UserJoin event)
	{
		PartyMember local = partyService.getLocalMember();
		if (local != null && event.getMemberId() == local.getMemberId())
		{
			return;
		}
		PartyClickerScore score;
		synchronized (board)
		{
			score = latest;
		}
		if (score != null)
		{
			// A fresh copy: a message object is stamped with its sender when sent
			send(new PartyClickerScore(score.getLifetimePoints(), score.getTier(), score.getAscensions()));
		}
	}

	@Subscribe
	public void onUserPart(UserPart event)
	{
		synchronized (board)
		{
			board.remove(event.getMemberId());
		}
		notifyChanged();
	}

	@Subscribe
	public void onPartyChanged(PartyChanged event)
	{
		synchronized (board)
		{
			board.clear();
		}
		notifyChanged();
	}

	private void send(PartyClickerScore score)
	{
		if (config.shareClickerScore() && partyService.isInParty())
		{
			partyService.send(score);
		}
	}

	private void notifyChanged()
	{
		Runnable l = listener;
		if (l != null)
		{
			SwingUtilities.invokeLater(l);
		}
	}
}
