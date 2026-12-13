package com.skedpojkar.multiplayer;

import com.skedpojkar.achievements.Achievement;
import com.skedpojkar.achievements.AchievementManager;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.PartyChanged;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.party.events.UserJoin;
import net.runelite.client.party.events.UserPart;

/**
 * Party tic-tac-toe over the RuneLite party service: sends and receives the
 * party messages and feeds them to {@link PartyGame}, which holds the rules.
 *
 * The first member to move is X, the next different member to move is O;
 * anyone else in the party watches. When someone joins mid-game, the members
 * already playing send them the board. If a player leaves, the game ends.
 */
@Slf4j
@Singleton
public class PartyTicTacToe
{
	private final PartyService partyService;
	private final AchievementManager achievements;
	private final PartyGame game = new PartyGame();

	/** Invoked on the Swing thread whenever the board changes. */
	@Setter
	private Runnable boardListener;

	@Inject
	public PartyTicTacToe(PartyService partyService, AchievementManager achievements)
	{
		this.partyService = partyService;
		this.achievements = achievements;
	}

	public boolean isInParty()
	{
		return partyService.isInParty();
	}

	public String getPartyStatus()
	{
		if (!partyService.isInParty())
		{
			return "Not in a party. Join one via the built-in Party plugin (same passphrase as your friend), then hit Refresh.";
		}
		String members = partyService.getMembers().stream()
			.map(PartyMember::getDisplayName)
			.collect(Collectors.joining(", "));
		return "In a party with: " + members;
	}

	public String[] getBoard()
	{
		synchronized (game)
		{
			return game.getBoard();
		}
	}

	/** One-line game status for the panel. */
	public String getGameStatus()
	{
		long me = localMemberId();
		if (me == PartyGame.NO_PLAYER)
		{
			return "Join a party to play.";
		}
		synchronized (game)
		{
			String mine = game.symbolOf(me);
			String winner = game.getWinner();
			if (TicTacToeRules.DRAW.equals(winner))
			{
				return "Draw!";
			}
			if (winner != null)
			{
				if (mine == null)
				{
					return winner + " wins!";
				}
				return winner.equals(mine) ? "You win!" : "You lose!";
			}

			String turn = game.nextTurn();
			if (mine == null)
			{
				return game.canMove(me)
					? "Make a move to play as " + turn + "."
					: "Watching — " + turn + " to move.";
			}
			return "You are " + mine + (mine.equals(turn)
				? " — your move." : " — waiting for " + turn + ".");
		}
	}

	public void sendMove(int cell)
	{
		// Local pre-check for responsiveness only; the authoritative check happens
		// when the message echoes back, identically on every client.
		long me = localMemberId();
		boolean allowed;
		synchronized (game)
		{
			allowed = game.canMove(me);
		}
		if (!partyService.isInParty() || !allowed)
		{
			return;
		}
		partyService.send(PartyGameMessage.move(cell));
	}

	public void sendReset()
	{
		if (!partyService.isInParty())
		{
			return;
		}
		partyService.send(PartyGameMessage.reset());
	}

	@Subscribe
	public void onPartyGameMessage(PartyGameMessage message)
	{
		long me = localMemberId();
		boolean wonNow = false;

		synchronized (game)
		{
			String action = message.getAction();
			if (PartyGameMessage.ACTION_RESET.equals(action))
			{
				game.reset();
			}
			else if (PartyGameMessage.ACTION_MOVE.equals(action))
			{
				if (game.applyMove(message.getMemberId(), message.getCell()))
				{
					String winner = game.getWinner();
					wonNow = winner != null && winner.equals(game.symbolOf(me));
				}
			}
			else if (PartyGameMessage.ACTION_SYNC.equals(action) && message.getMemberId() != me)
			{
				game.adoptSync(message.getBoard(), message.getXPlayer(), message.getOPlayer());
			}
		}
		if (wonNow)
		{
			achievements.count(Achievement.UNDEFEATED, 5);
		}
		notifyBoardChanged();
	}

	/** Someone joined our party: if a game is under way, send them the board. */
	@Subscribe
	public void onUserJoin(UserJoin event)
	{
		if (event.getMemberId() == localMemberId() || !partyService.isInParty())
		{
			return;
		}
		PartyGameMessage sync;
		synchronized (game)
		{
			if (!game.hasMoves())
			{
				return;
			}
			sync = PartyGameMessage.sync(game);
		}
		partyService.send(sync);
	}

	/** A player leaving ends the game for everyone; watchers leaving changes nothing. */
	@Subscribe
	public void onUserPart(UserPart event)
	{
		boolean changed;
		synchronized (game)
		{
			changed = game.playerLeft(event.getMemberId());
		}
		if (changed)
		{
			notifyBoardChanged();
		}
	}

	@Subscribe
	public void onPartyChanged(PartyChanged event)
	{
		synchronized (game)
		{
			game.reset();
		}
		notifyBoardChanged();
	}

	private long localMemberId()
	{
		PartyMember local = partyService.getLocalMember();
		return local == null ? PartyGame.NO_PLAYER : local.getMemberId();
	}

	private void notifyBoardChanged()
	{
		Runnable listener = boardListener;
		if (listener != null)
		{
			SwingUtilities.invokeLater(listener);
		}
	}
}
