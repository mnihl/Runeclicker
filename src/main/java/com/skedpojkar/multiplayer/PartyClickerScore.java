package com.skedpojkar.multiplayer;

import lombok.EqualsAndHashCode;
import lombok.Value;
import net.runelite.client.party.messages.PartyMemberMessage;

/**
 * A party member's Runeclicker score, for the party leaderboard. Sent over
 * RuneLite's party websocket (only party members receive it) and serialized
 * with gson, so keep fields simple.
 */
@Value
@EqualsAndHashCode(callSuper = true)
public class PartyClickerScore extends PartyMemberMessage
{
	double lifetimePoints;
	int tier;
	int ascensions;
}
