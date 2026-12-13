package com.skedpojkar.panel;

import com.skedpojkar.SkedpojkarConfig;
import com.skedpojkar.sound.Sound;
import com.skedpojkar.sound.SoundEngine;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import net.runelite.client.util.LinkBrowser;

/**
 * The Info tab: what the plugin does and how to use it, for people who will
 * never read the README. First tab so new users land on it.
 */
public class WelcomePanel extends JPanel
{
	private static final String ISSUES_URL = "https://github.com/mnihl/Skedpojkar-plugin/issues";

	public WelcomePanel(SkedpojkarConfig config, SoundEngine soundEngine)
	{
		setLayout(new BorderLayout());

		JPanel content = new JPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		content.setOpaque(false);

		header(content, "Welcome to Skedpojkar");
		text(content, "Fun sounds, chat messages and side-panel minigames.");

		header(content, "Announcements");
		text(content, "Sounds and/or chat messages for in-game events: your level-ups"
			+ " and deaths, PvP hits and kills, clan broadcasts (kills, deaths, drops),"
			+ " Hallowed Sepulchre floor 5, the Corrupted Gauntlet, passing the"
			+ " Al Kharid gate, new collection log slots, quests, combat tasks,"
			+ " pets, and more. Every trigger has its own toggle in the"
			+ " plugin settings.");
		text(content, "Sounds work out of the box. To replace one, drop an uncompressed"
			+ " PCM .wav with the right name into .runelite/skedpojkar-sounds/ — the"
			+ " folder and a README listing the names are created automatically.");
		soundTester(content, config, soundEngine);

		header(content, "Runeclicker");
		text(content, "A runecrafting idle clicker. Click the rune to craft, buy"
			+ " upgrades that craft for you, and prestige up the rune tiers"
			+ " Air → Wrath — each tier boosts your buildings x1.5 and your"
			+ " clicks x1.25 for good. Beyond Wrath lies the Runespan.");
		text(content, "Crits, golden runes and building upgrades await. Shift-click a Buy"
			+ " button to buy up to 10 at once, Ctrl-click to buy as many as you"
			+ " can afford. Progress is saved per character and"
			+ " only accrues while you're logged in — no offline gains.");

		header(content, "Tic-tac-toe & party");
		text(content, "TTT: play against a simple AI. Party: play a friend for real"
			+ " and compare Runeclicker progress on a leaderboard. Everyone installs"
			+ " this plugin and joins the same party (the built-in Party plugin, same"
			+ " passphrase). Whoever moves first is X, the next player to move is O;"
			+ " anyone else in the party watches. Sharing your score can be turned"
			+ " off in the plugin settings.");

		header(content, "Achievements");
		text(content, "Earned across the whole plugin — Runeclicker, in-game events"
			+ " and the side-panel games. See them all in the Ach. tab.");

		header(content, "Bugs & ideas");
		text(content, "Something broken, or something you wish this plugin did?"
			+ " Tell us on GitHub:");
		JButton issues = new JButton("Open GitHub issues");
		issues.setAlignmentX(Component.LEFT_ALIGNMENT);
		issues.addActionListener(e -> LinkBrowser.browse(ISSUES_URL));
		content.add(issues);
		content.add(Box.createVerticalStrut(8));

		header(content, "Fair play");
		text(content, "This is a fan-made plugin for fun. It performs no input"
			+ " automation, sends nothing to the game, and never plays on your"
			+ " behalf.");

		JScrollPane scroll = new JScrollPane(content,
			JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		add(scroll, BorderLayout.CENTER);
	}

	/** A sound picker and Play button, to hear a sound (and the volume) without waiting for it to trigger. */
	private static void soundTester(JPanel parent, SkedpojkarConfig config, SoundEngine soundEngine)
	{
		JComboBox<Sound> picker = new JComboBox<>(Sound.values());
		picker.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index,
				boolean isSelected, boolean cellHasFocus)
			{
				String name = value instanceof Sound ? ((Sound) value).getFileNames()[0].replace(".wav", "") : "";
				return super.getListCellRendererComponent(list, name, index, isSelected, cellHasFocus);
			}
		});
		JButton play = new JButton("Play");
		play.setToolTipText("Uses your volume setting and any replacement file");
		play.addActionListener(e ->
		{
			if (!config.soundsEnabled() || config.soundVolume() <= 0)
			{
				play.setToolTipText("Sounds are off (or volume 0) in the plugin settings");
				return;
			}
			soundEngine.play((Sound) picker.getSelectedItem());
		});

		JPanel row = new JPanel(new BorderLayout(4, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
		row.add(picker, BorderLayout.CENTER);
		row.add(play, BorderLayout.EAST);
		parent.add(row);
		parent.add(Box.createVerticalStrut(8));
	}

	private static void header(JPanel parent, String title)
	{
		JLabel label = new JLabel(title);
		label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		label.setBorder(BorderFactory.createEmptyBorder(6, 0, 4, 0));
		parent.add(label);
	}

	private static void text(JPanel parent, String body)
	{
		JLabel label = new JLabel("<html><body style='width:165px'>" + body + "</body></html>");
		label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
		parent.add(label);
	}
}
