package com.skedpojkar.panel;

import com.skedpojkar.SkedpojkarConfig;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import com.skedpojkar.multiplayer.PartyTicTacToe;
import com.skedpojkar.sound.SoundEngine;
import java.awt.BorderLayout;
import javax.swing.JTabbedPane;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.PluginPanel;

/**
 * The sidebar panel: one tab per minigame/feature.
 */
public class SkedpojkarPanel extends PluginPanel
{
	@Getter
	private final RuneClickerPanel runeClickerPanel;
	@Getter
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

	public SkedpojkarPanel(SkedpojkarConfig config, ConfigManager configManager, Client client,
		ClientThread clientThread, ItemManager itemManager, PartyTicTacToe partyTicTacToe,
		PartyLeaderboard leaderboard, com.skedpojkar.achievements.AchievementManager achievements,
		SoundEngine soundEngine)
	{
		super(false);
		setLayout(new BorderLayout());

		runeClickerPanel = new RuneClickerPanel(config, configManager, client, clientThread, itemManager,
			achievements, leaderboard);
		achievementsPanel = new AchievementsPanel(achievements);

		JTabbedPane tabs = new JTabbedPane();
		// Small clean font + short titles to keep the tab strip compact in the
		// 225px sidebar (the RuneLite look wraps extra tabs into even rows)
		tabs.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 11));
		tabs.addTab("Info", new WelcomePanel(config, soundEngine));
		tabs.addTab("Clicker", runeClickerPanel);
		tabs.addTab("TTT", new TicTacToePanel(achievements));
		tabs.addTab("Facts", new FactsPanel(achievements));
		tabs.addTab("Party", new MultiplayerPanel(partyTicTacToe, leaderboard));
		tabs.addTab("Ach.", null, achievementsPanel, "Achievements");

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
