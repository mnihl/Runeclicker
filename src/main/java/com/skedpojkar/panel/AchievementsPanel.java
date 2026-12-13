package com.skedpojkar.panel;

import com.skedpojkar.achievements.Achievement;
import com.skedpojkar.achievements.AchievementManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;

/**
 * Every achievement in the plugin, grouped by where it is earned. Unlocked
 * ones are orange with a tick; counted ones show their progress (3/10);
 * secret ones stay "???" until earned. Redraws whenever one unlocks or makes
 * progress, and when the character changes.
 */
public class AchievementsPanel extends JPanel
{
	private final AchievementManager achievements;
	private final JLabel summaryLabel = new JLabel();
	private final Map<Achievement.Group, JLabel> groupHeaders = new EnumMap<>(Achievement.Group.class);
	private final JLabel[] labels = new JLabel[Achievement.values().length];

	public AchievementsPanel(AchievementManager achievements)
	{
		this.achievements = achievements;

		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		summaryLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));

		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);

		Achievement[] all = Achievement.values();
		for (Achievement.Group group : Achievement.Group.values())
		{
			JLabel header = new JLabel();
			header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
			header.setBorder(BorderFactory.createEmptyBorder(8, 0, 2, 0));
			header.setAlignmentX(Component.LEFT_ALIGNMENT);
			groupHeaders.put(group, header);
			list.add(header);

			for (int i = 0; i < all.length; i++)
			{
				if (all[i].getGroup() != group)
				{
					continue;
				}
				labels[i] = new JLabel();
				labels[i].setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
				labels[i].setAlignmentX(Component.LEFT_ALIGNMENT);
				labels[i].setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
				list.add(labels[i]);
			}
		}

		JScrollPane scroll = new JScrollPane(list,
			JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());

		add(summaryLabel, BorderLayout.NORTH);
		add(scroll, BorderLayout.CENTER);

		// Unlocks and progress can happen on the client thread; redraw on the Swing thread.
		// The plugin clears this listener when it shuts down.
		achievements.setChangeListener(() -> SwingUtilities.invokeLater(this::refresh));
		refresh();
	}

	/** Redraws the list from the current character's saved unlocks. */
	public void refresh()
	{
		Set<String> unlocked = achievements.getUnlocked();
		Achievement[] all = Achievement.values();
		int total = 0;
		Map<Achievement.Group, int[]> perGroup = new EnumMap<>(Achievement.Group.class);
		for (Achievement.Group group : Achievement.Group.values())
		{
			perGroup.put(group, new int[2]);
		}

		for (int i = 0; i < all.length; i++)
		{
			Achievement a = all[i];
			boolean got = unlocked.contains(a.name());
			int[] counts = perGroup.get(a.getGroup());
			counts[1]++;
			if (got)
			{
				counts[0]++;
				total++;
				labels[i].setText(html("&#10003; " + a.getDisplayName()));
				labels[i].setForeground(ColorScheme.BRAND_ORANGE);
				labels[i].setToolTipText(a.getDescription() + " — done!");
			}
			else if (a.isSecret())
			{
				labels[i].setText(html("? ???"));
				labels[i].setForeground(Color.GRAY);
				labels[i].setToolTipText("A secret achievement. Figure it out.");
			}
			else
			{
				String progress = a.isCounted()
					? " (" + Math.min(achievements.getProgress(a), a.getNeeded()) + "/" + a.getNeeded() + ")"
					: "";
				labels[i].setText(html("&#9675; " + a.getDisplayName() + progress));
				labels[i].setForeground(Color.GRAY);
				labels[i].setToolTipText("How: " + a.getDescription());
			}
		}

		summaryLabel.setText("Achievements: " + total + " / " + all.length);
		for (Map.Entry<Achievement.Group, JLabel> entry : groupHeaders.entrySet())
		{
			int[] counts = perGroup.get(entry.getKey());
			entry.getValue().setText(entry.getKey().getTitle() + " (" + counts[0] + "/" + counts[1] + ")");
		}
	}

	/** Wraps long names inside the narrow sidebar instead of widening it. */
	private static String html(String inner)
	{
		return "<html><body style='width:170px'>" + inner + "</body></html>";
	}
}
