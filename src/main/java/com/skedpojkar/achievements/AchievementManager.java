package com.skedpojkar.achievements;

import com.google.common.base.Strings;
import com.skedpojkar.RuneClickerConfig;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Text;

/** Stores unlocks per character, preserving retired IDs for older plugin versions. */
@Slf4j
@Singleton
public class AchievementManager
{
	private static final String UNLOCKED_KEY = "achievements";

	@Inject
	private ConfigManager configManager;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private RuneClickerConfig config;

	/** The panel schedules a redraw on the Swing thread after each unlock. */
	@Setter
	private Runnable changeListener;

	/** The unlocked achievement ids for the current character. */
	public Set<String> getUnlocked()
	{
		return new HashSet<>(Text.fromCSV(Strings.nullToEmpty(
			configManager.getRSProfileConfiguration(RuneClickerConfig.GROUP, UNLOCKED_KEY))));
	}

	/** Unlocks an achievement (idempotent) and announces it in the chatbox. */
	public void unlock(Achievement achievement)
	{
		Set<String> unlocked = getUnlocked();
		if (configManager.getRSProfileKey() == null || !unlocked.add(achievement.name()))
		{
			return;
		}
		configManager.setRSProfileConfiguration(RuneClickerConfig.GROUP, UNLOCKED_KEY, Text.toCSV(unlocked));
		log.debug("Achievement unlocked: {}", achievement.name());
		Runnable listener = changeListener;
		if (listener != null)
		{
			listener.run();
		}
		if (config.chatMessagesEnabled())
		{
			clientThread.invokeLater(() ->
			{
				if (client.getGameState() == GameState.LOGGED_IN)
				{
					client.addChatMessage(ChatMessageType.GAMEMESSAGE, "",
						"Achievement unlocked: " + achievement.getDisplayName() + "!", null);
				}
			});
		}
	}
}
