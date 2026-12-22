package com.skedpojkar.panel;

import com.skedpojkar.RuneClickerConfig;
import com.skedpojkar.achievements.AchievementManager;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import java.awt.BorderLayout;
import javax.swing.JTabbedPane;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Runeclicker opens directly on the game, with achievements and party scores alongside.
 */
public class MainPanel extends PluginPanel
{
	private final RuneClickerPanel runeClickerPanel;
	private final AchievementsPanel achievementsPanel;

	/**
	 * Pin the panel to RuneLite's standard sidebar width. Without this, wide
	 * content (the tab strip, long labels) increases our preferred width and
	 * the client resizes the whole game window to fit the sidebar.
	 */
	@Override
	public java.awt.Dimension getPreferredSize()
	{
		return new java.awt.Dimension(PluginPanel.PANEL_WIDTH, super.getPreferredSize().height);
	}

	@Override
	public java.awt.Dimension getMinimumSize()
	{
		// Swing layouts fall back to minimum size when space is tight — if the
		// content's minimum exceeds the sidebar width, the client still grows
		return new java.awt.Dimension(PluginPanel.PANEL_WIDTH, super.getMinimumSize().height);
	}

	public MainPanel(RuneClickerConfig config, ConfigManager configManager, Client client,
		ItemManager itemManager, PartyLeaderboard leaderboard, AchievementManager achievements)
	{
		super(false);
		setLayout(new BorderLayout());

		runeClickerPanel = new RuneClickerPanel(config, configManager, client, itemManager,
			achievements, leaderboard);
		achievementsPanel = new AchievementsPanel(achievements);

		JTabbedPane tabs = new JTabbedPane();
		// Small clean font + short titles to keep the tab strip compact in the
		// 225px sidebar (the RuneLite look wraps extra tabs into even rows)
		tabs.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 11));
		tabs.addTab("Play", runeClickerPanel);
		tabs.addTab("Achievements", achievementsPanel);
		tabs.addTab("Party", null, new LeaderboardPanel(leaderboard), "Party leaderboard");

		add(tabs, BorderLayout.CENTER);
	}

	/** Stops the clicker's timers and saves it; call when the plugin shuts down. */
	public void shutDown()
	{
		runeClickerPanel.shutDown();
	}

	/** The character changed: reload everything that is saved per character. */
	public void onProfileChanged()
	{
		runeClickerPanel.refresh();
		achievementsPanel.refresh();
	}
}
