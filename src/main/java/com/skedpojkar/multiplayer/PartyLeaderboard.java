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
 * Sends our score to the party (when sharing is on) and collects everyone's
 * into a {@link ClickerLeaderboard}, which holds the ranking rules.
 */
@Singleton
public class PartyLeaderboard
{
	/** One member's score as the panel shows it. */
	@Value
	public static class Row
	{
		String name;
		ClickerLeaderboard.Score score;
		boolean you;
	}

	@Inject
	private PartyService partyService;

	@Inject
	private RuneClickerConfig config;

	@Inject
	private AchievementManager achievements;

	private final ClickerLeaderboard board = new ClickerLeaderboard();

	/** Our latest score, resent to members who join; null until the clicker publishes one. */
	private volatile PartyClickerScore latest;

	/** Invoked on the Swing thread whenever the board changes. */
	@Setter
	private Runnable listener;

	/** Shares our current score with the party, if sharing is on and we're in one. */
	public void publish(double lifetimePoints, int tier, int ascensions)
	{
		latest = new PartyClickerScore(lifetimePoints, tier, ascensions);
		sendLatest();
	}

	/** Stops sharing (e.g. on logout); our row drops off once it goes stale. */
	public void stopPublishing()
	{
		latest = null;
	}

	public boolean isInParty()
	{
		return partyService.isInParty();
	}

	/** The current board, best first, with display names resolved. Empty when not in a party. */
	public List<Row> getRows()
	{
		List<Row> rows = new ArrayList<>();
		if (isInParty())
		{
			for (ClickerLeaderboard.Score score : board.ranking(System.currentTimeMillis()))
			{
				PartyMember member = partyService.getMemberById(score.getMemberId());
				if (member != null)
				{
					rows.add(new Row(member.getDisplayName(), score, isYou(score.getMemberId())));
				}
			}
		}
		return rows;
	}

	private boolean isYou(long memberId)
	{
		PartyMember local = partyService.getLocalMember();
		return local != null && local.getMemberId() == memberId;
	}

	@Subscribe
	public void onPartyClickerScore(PartyClickerScore message)
	{
		long now = System.currentTimeMillis();
		board.update(message.getMemberId(), message.getLifetimePoints(), message.getTier(), message.getAscensions(), now);
		PartyMember local = partyService.getLocalMember();
		if (local != null && board.isLeader(local.getMemberId(), now))
		{
			achievements.unlock(Achievement.PARTY_CHAMPION);
		}
		notifyChanged();
	}

	/** Someone joined: send them our score so the board fills in straight away. */
	@Subscribe
	public void onUserJoin(UserJoin event)
	{
		if (!isYou(event.getMemberId()))
		{
			sendLatest();
		}
	}

	@Subscribe
	public void onUserPart(UserPart event)
	{
		board.remove(event.getMemberId());
		notifyChanged();
	}

	@Subscribe
	public void onPartyChanged(PartyChanged event)
	{
		board.clear();
		notifyChanged();
	}

	private void sendLatest()
	{
		PartyClickerScore score = latest;
		if (score != null && config.shareClickerScore() && isInParty())
		{
			// A fresh copy: a message object is stamped with its sender when sent
			partyService.send(new PartyClickerScore(score.getLifetimePoints(), score.getTier(), score.getAscensions()));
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
