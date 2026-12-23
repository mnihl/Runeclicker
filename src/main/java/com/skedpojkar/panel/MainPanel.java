package com.skedpojkar.panel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import javax.inject.Inject;
import javax.swing.JTabbedPane;
import net.runelite.client.ui.PluginPanel;

/** The sidebar: the game, with achievements and party scores alongside. */
public class MainPanel extends PluginPanel
{
	private final RuneClickerPanel game;
	private final AchievementsPanel achievements;

	@Inject
	MainPanel(RuneClickerPanel game, AchievementsPanel achievements, LeaderboardPanel leaderboard)
	{
		super(false);
		this.game = game;
		this.achievements = achievements;
		setLayout(new BorderLayout());

		JTabbedPane tabs = new JTabbedPane();
		tabs.setFont(Ui.font(Font.PLAIN, 11)); // small, to fit the narrow sidebar
		tabs.addTab("Play", game);
		tabs.addTab("Achievements", achievements);
		tabs.addTab("Party", null, leaderboard, "Party leaderboard");
		add(tabs, BorderLayout.CENTER);
	}

	// Pinned to RuneLite's sidebar width, minimum included: wider content would
	// make the client resize the whole game window to fit it.
	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(PANEL_WIDTH, super.getPreferredSize().height);
	}

	@Override
	public Dimension getMinimumSize()
	{
		return new Dimension(PANEL_WIDTH, super.getMinimumSize().height);
	}

	/** Stops the clicker's timers and saves it; call when the plugin shuts down. */
	public void shutDown()
	{
		game.shutDown();
	}

	/** The character changed: reload everything that is saved per character. */
	public void onProfileChanged()
	{
		game.refresh();
		achievements.refresh();
	}
}
