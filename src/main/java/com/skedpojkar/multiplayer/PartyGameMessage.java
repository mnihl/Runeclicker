package com.skedpojkar.multiplayer;

import lombok.EqualsAndHashCode;
import lombok.Value;
import net.runelite.client.party.messages.PartyMemberMessage;

/**
 * Message relayed between party members over RuneLite's party websocket.
 * Serialized with gson by the party service, so keep fields simple.
 *
 * A move uses {@code cell}; a sync carries the whole game ({@code board} as
 * 9 characters plus the two players' member ids) for members who joined
 * mid-game. Unused fields are left at their defaults.
 */
@Value
@EqualsAndHashCode(callSuper = true)
public class PartyGameMessage extends PartyMemberMessage
{
	public static final String ACTION_MOVE = "move";
	public static final String ACTION_RESET = "reset";
	public static final String ACTION_SYNC = "sync";

	String action;
	int cell;
	String board;
	long xPlayer;
	long oPlayer;

	public static PartyGameMessage move(int cell)
	{
		return new PartyGameMessage(ACTION_MOVE, cell, null, PartyGame.NO_PLAYER, PartyGame.NO_PLAYER);
	}

	public static PartyGameMessage reset()
	{
		return new PartyGameMessage(ACTION_RESET, -1, null, PartyGame.NO_PLAYER, PartyGame.NO_PLAYER);
	}

	public static PartyGameMessage sync(PartyGame game)
	{
		return new PartyGameMessage(ACTION_SYNC, -1, game.boardText(), game.getXPlayer(), game.getOPlayer());
	}
}
