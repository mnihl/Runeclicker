package com.skedpojkar.announce;

import com.skedpojkar.SkedpojkarConfig;
import com.skedpojkar.achievements.Achievement;
import com.skedpojkar.achievements.AchievementManager;
import com.skedpojkar.sound.Sound;
import com.skedpojkar.sound.SoundEngine;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.Text;

/**
 * Feature 1: reacts to in-game events with local chat messages and sounds.
 *
 * Triggers are keyed by event/message type only, never by player name —
 * player-targeted triggers are rejected by RuneLite (generic player
 * highlighting, see the Rejected-or-Rolled-Back-Features wiki page).
 */
@Slf4j
@Singleton
public class AnnouncementTriggers
{
	// PvP kill attribution: the API has no "you killed X" event, so we count a kill
	// as ours if we landed a hitsplat on the player within this window before death.
	private static final long KILL_ATTRIBUTION_WINDOW_MS = 5_000L;
	private static final long PVP_KILL_SOUND_DELAY_MS = 2_000L;
	private static final int PVP_ZERO_HIT_CHANCE_PERCENT = 30;

	// The secret PM sequence: these phrases must arrive in this order as private
	// messages (each its own PM, exact match, case-insensitive) to trigger the
	// reaction. Hardcoded on purpose.
	private static final String[] PM_SEQUENCE_PHRASES = {
		"buying",
		"gf",
		"10k",
	};

	@Inject
	private Client client;

	@Inject
	private SkedpojkarConfig config;

	@Inject
	private SoundEngine soundEngine;

	@Inject
	private ItemManager itemManager;

	@Inject
	private AchievementManager achievements;

	private final Map<Skill, Integer> previousLevels = new EnumMap<>(Skill.class);
	private final Map<String, Long> lastPvpHit = new HashMap<>();
	private final Random random = new Random();

	private WorldPoint lastTickPosition;
	private final PmSequence pmSequence = new PmSequence(PM_SEQUENCE_PHRASES);
	private boolean bankWarnedThisSession;

	// Player-owned-house check, restarted on every region load
	private final HouseScan houseScan = new HouseScan();

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGING_IN)
		{
			previousLevels.clear();
			lastPvpHit.clear();
			lastTickPosition = null;
			pmSequence.reset();
			bankWarnedThisSession = false;
		}
		else if (event.getGameState() == GameState.LOADING)
		{
			// Every region load could be a house teleport; collect objects and judge later
			houseScan.start();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		// The first StatChanged per skill after login is the baseline, not a level-up
		Integer previous = previousLevels.put(event.getSkill(), event.getLevel());
		if (previous == null || event.getLevel() <= previous || !config.announceLevelUps())
		{
			return;
		}

		announce("Level up: " + event.getSkill().getName() + " is now " + event.getLevel() + ". Gamer.");
		soundEngine.play(Sound.LEVEL_UP);
	}

	/**
	 * Tracks our hits on other players (for kill attribution) and plays the
	 * PvP zero-hit sound on a 30% roll.
	 */
	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (!(event.getActor() instanceof Player) || event.getActor() == client.getLocalPlayer())
		{
			return;
		}
		Hitsplat hitsplat = event.getHitsplat();
		if (!hitsplat.isMine())
		{
			return;
		}

		Player player = (Player) event.getActor();
		if (player.getName() != null)
		{
			lastPvpHit.put(Text.standardize(player.getName()), System.currentTimeMillis());
		}

		if (hitsplat.getAmount() == 0)
		{
			achievements.count(Achievement.WHIFF_MASTER);
			if (config.pvpZeroHitSound() && random.nextInt(100) < PVP_ZERO_HIT_CHANCE_PERCENT)
			{
				soundEngine.play(Sound.PVP_ZERO_HIT);
			}
		}
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (!(event.getActor() instanceof Player))
		{
			return;
		}
		Player player = (Player) event.getActor();

		if (player == client.getLocalPlayer())
		{
			if (config.announceOwnDeath())
			{
				announce("You died.");
				soundEngine.play(Sound.OWN_DEATH);
			}
			return;
		}

		// PvP kill: we damaged this player recently, so count the kill as ours
		String key = player.getName() == null ? null : Text.standardize(player.getName());
		Long lastHit = key == null ? null : lastPvpHit.remove(key);
		if (lastHit != null && System.currentTimeMillis() - lastHit < KILL_ATTRIBUTION_WINDOW_MS)
		{
			achievements.count(Achievement.PVP_MENACE);
			if (config.pvpKillSound())
			{
				soundEngine.play(Sound.PVP_KILL, PVP_KILL_SOUND_DELAY_MS);
			}
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		String message = Text.removeTags(event.getMessage());

		switch (event.getType())
		{
			// SPAM is the "Game: Filtered" message type — completion/duration
			// messages (Sepulchre, Gauntlet) often arrive as SPAM, not GAMEMESSAGE
			case GAMEMESSAGE:
			case SPAM:
				handleGameMessage(message);
				break;

			// System broadcasts in the clan channel (kills, deaths, drops, ...).
			// Matched by broadcast type only — never by who is mentioned.
			case CLAN_MESSAGE:
				handleClanBroadcast(message);
				break;

			// Any member talking in the clan or friends channel
			case CLAN_CHAT:
			case FRIENDSCHAT:
				if (config.clanChatSound())
				{
					soundEngine.play(Sound.CLAN_CHAT);
				}
				break;

			// Incoming private messages: secret-sequence detection.
			// Matches message content only, regardless of who sent it.
			case PRIVATECHAT:
				handlePrivateMessage(message);
				break;

			default:
				break;
		}
	}

	/** Game messages about your own character: completions, collection log, pets. */
	private void handleGameMessage(String message)
	{
		switch (GameMessage.classify(message))
		{
			case SEPULCHRE_FLOOR_5:
				achievements.unlock(Achievement.FLOOR_5_ENJOYER);
				playIf(config.sepulchreSound(), Sound.SEPULCHRE_FLOOR_5);
				break;
			case CORRUPTED_GAUNTLET:
				achievements.unlock(Achievement.CORRUPTED);
				playIf(config.goodJobSound(), Sound.GOOD_JOB);
				break;
			case COLLECTION_LOG:
				achievements.count(Achievement.COLLECTOR);
				playIf(config.collectionLogSound(), Sound.COLLECTION_LOG);
				break;
			case QUEST_COMPLETE:
				achievements.count(Achievement.QUESTER);
				playIf(config.questSound(), Sound.QUEST_COMPLETE);
				break;
			case COMBAT_TASK:
				achievements.count(Achievement.TASKMASTER);
				playIf(config.combatTaskSound(), Sound.COMBAT_TASK);
				break;
			case PET:
				achievements.unlock(Achievement.FUNNY_FEELING);
				if (config.petAnnouncement())
				{
					announce("PET DROP! Screenshot it before you forget.");
					soundEngine.play(Sound.PET_DROP);
				}
				break;
			default:
				break;
		}
	}

	private void playIf(boolean enabled, Sound sound)
	{
		if (enabled)
		{
			soundEngine.play(sound);
		}
	}

	/** Feeds an incoming PM to the secret sequence; completing it triggers the reaction. */
	private void handlePrivateMessage(String message)
	{
		if (pmSequence.advance(message))
		{
			achievements.unlock(Achievement.THE_SEQUENCE);
			announce("The secret sequence has been spoken.");
			soundEngine.play(Sound.PM_SEQUENCE);
		}
	}

	private void handleClanBroadcast(String message)
	{
		switch (ClanBroadcast.classify(message))
		{
			case DEATH:
				if (config.clanDeathSound())
				{
					soundEngine.play(Sound.CLAN_DEATH);
				}
				break;
			case KILL:
				if (config.clanKillSound())
				{
					soundEngine.play(Sound.CLAN_KILL);
				}
				break;
			case DROP:
				if (config.clanDropSound())
				{
					soundEngine.play(Sound.CLAN_DROP);
				}
				break;
			default:
				break;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}

		checkGateCrossing(local);
		checkHouseAmenities();
	}

	/** Passing the Al Kharid toll gate: sound, achievement, and the Prince Ali joke. */
	private void checkGateCrossing(Player local)
	{
		WorldPoint current = local.getWorldLocation();
		WorldPoint previous = lastTickPosition;
		lastTickPosition = current;

		if (previous == null || !TollGate.crossed(previous.getX(), previous.getY(), previous.getPlane(),
			current.getX(), current.getY(), current.getPlane()))
		{
			return;
		}

		achievements.count(Achievement.TOLL_DODGER);
		if (config.goodJobSound())
		{
			soundEngine.play(Sound.GOOD_JOB);
		}
		if (config.princeAliGateMessage()
			&& Quest.PRINCE_ALI_RESCUE.getState(client) == QuestState.FINISHED)
		{
			announce("Hey, you've done Prince Ali Rescue, wow!");
		}
	}

	/**
	 * A few ticks after a region load, judge whether we're in a player-owned house
	 * that lacks the best pool and/or jewellery box.
	 */
	private void checkHouseAmenities()
	{
		HouseScan.Verdict verdict = houseScan.tick();
		if (verdict == HouseScan.Verdict.PENDING)
		{
			return;
		}
		if (!houseScan.getSeenNames().isEmpty())
		{
			log.debug("Instance scan: {} objects={}", verdict, houseScan.getSeenNames());
		}
		if (verdict == HouseScan.Verdict.LACKING && config.houseAmenitiesCheck())
		{
			achievements.unlock(Achievement.HOMEOWNERS_SHAME);
			announce("Brokie house.");
		}
	}

	/**
	 * Collects object names while a (possible) house is loading. Only runs in
	 * instanced regions, which is where player-owned houses live.
	 */
	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (!houseScan.isScanning() || !client.getTopLevelWorldView().isInstance())
		{
			return;
		}

		ObjectComposition def = client.getObjectDefinition(event.getGameObject().getId());
		if (def != null && def.getImpostorIds() != null)
		{
			// Built furniture (pools, jewellery boxes...) are varbit-transformed
			// objects: the base definition is a nameless hotspot, the impostor is
			// what's actually built
			def = def.getImpostor();
		}
		String name = def == null ? null : def.getName();
		if (name != null && !"null".equals(name))
		{
			houseScan.see(name);
		}
	}

	/**
	 * Warns (once per session) when the bank is opened and its rough value —
	 * GE prices via ItemManager — is under the configured threshold.
	 */
	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.BANK
			|| !config.bankValueWarning() || bankWarnedThisSession)
		{
			return;
		}

		ItemContainer bank = event.getItemContainer();
		if (bank == null)
		{
			return;
		}

		long total = 0;
		for (Item item : bank.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				total += (long) itemManager.getItemPrice(item.getId()) * item.getQuantity();
			}
		}

		if (total < config.bankValueThreshold())
		{
			bankWarnedThisSession = true;
			achievements.unlock(Achievement.BROKIE_CERTIFIED);
			announce("Pfft. Bank value under " + String.format("%,d", config.bankValueThreshold())
				+ ". Brokie.");
		}
	}

	private void announce(String message)
	{
		if (config.chatMessagesEnabled() && client.getGameState() == GameState.LOGGED_IN)
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
		}
	}
}
