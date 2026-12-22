package com.skedpojkar;

import com.google.inject.Provides;
import com.skedpojkar.achievements.AchievementManager;
import com.skedpojkar.multiplayer.PartyClickerScore;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import com.skedpojkar.panel.MainPanel;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.party.WSClient;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "Runeclicker",
	description = "Craft runes in an idle sidebar game, unlock upgrades, ascend the Runespan and compare scores with your party.",
	tags = {"idle", "clicker", "runecrafting", "minigame", "party", "leaderboard"}
)
public class RuneClickerPlugin extends Plugin
{
	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private EventBus eventBus;

	@Inject
	private WSClient wsClient;

	@Inject
	private ItemManager itemManager;

	@Inject
	private Client client;

	@Inject
	private RuneClickerConfig config;

	@Inject
	private AchievementManager achievementManager;

	@Inject
	private PartyLeaderboard partyLeaderboard;

	private MainPanel panel;
	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		eventBus.register(partyLeaderboard);
		wsClient.registerMessage(PartyClickerScore.class);

		panel = new MainPanel(config, configManager, client, itemManager,
			partyLeaderboard, achievementManager);
		navButton = NavigationButton.builder()
			.tooltip("Runeclicker")
			.icon(ImageUtil.loadImageResource(RuneClickerPlugin.class, "icon.png"))
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		log.info("Runeclicker started");
	}

	@Override
	protected void shutDown()
	{
		// navButton can be null if startUp failed partway through
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
		}
		wsClient.unregisterMessage(PartyClickerScore.class);
		eventBus.unregister(partyLeaderboard);
		partyLeaderboard.setListener(null);
		partyLeaderboard.stopPublishing();
		achievementManager.setChangeListener(null);
		MainPanel oldPanel = panel;
		if (oldPanel != null)
		{
			// Swing objects belong to the Swing thread. RuneLite normally calls
			// shutDown() on it, so this saves before a restarted plugin loads
			if (SwingUtilities.isEventDispatchThread())
			{
				oldPanel.shutDown();
			}
			else
			{
				SwingUtilities.invokeLater(oldPanel::shutDown);
			}
		}
		panel = null;
		navButton = null;

		log.info("Runeclicker stopped");
	}

	/** Clicker progress and achievements are stored per character, so re-read them when the character changes. */
	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		MainPanel currentPanel = panel;
		if (currentPanel != null)
		{
			SwingUtilities.invokeLater(currentPanel::onProfileChanged);
		}
	}

	@Provides
	RuneClickerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(RuneClickerConfig.class);
	}
}
