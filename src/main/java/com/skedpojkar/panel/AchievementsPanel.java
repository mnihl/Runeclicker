package com.skedpojkar.panel;

import com.skedpojkar.achievements.Achievement;
import com.skedpojkar.achievements.AchievementManager;
import com.skedpojkar.clicker.RuneClickerGame;
import java.awt.BorderLayout;
import java.awt.Color;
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

/** Shows the income bonus separately from the total, which includes Party Champion. */
public class AchievementsPanel extends JPanel
{
	private final AchievementManager achievements;
	private final JLabel summary = new JLabel();
	private final Map<Achievement, JLabel> labels = new EnumMap<>(Achievement.class);

	public AchievementsPanel(AchievementManager achievements)
	{
		this.achievements = achievements;
		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		summary.setFont(summary.getFont().deriveFont(Font.BOLD, 13f));
		add(summary, BorderLayout.NORTH);

		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setOpaque(false);
		for (Achievement achievement : Achievement.values())
		{
			JLabel label = new JLabel();
			label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
			label.setBorder(BorderFactory.createEmptyBorder(3, 0, 5, 0));
			labels.put(achievement, label);
			list.add(label);
		}
		JScrollPane scroll = new JScrollPane(list,
			JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		add(scroll, BorderLayout.CENTER);

		achievements.setChangeListener(() -> SwingUtilities.invokeLater(this::refresh));
		refresh();
	}

	public void refresh()
	{
		Set<String> unlocked = achievements.getUnlocked();
		int total = 0;
		for (Map.Entry<Achievement, JLabel> entry : labels.entrySet())
		{
			Achievement achievement = entry.getKey();
			JLabel label = entry.getValue();
			boolean earned = unlocked.contains(achievement.name());
			if (earned)
			{
				total++;
			}
			label.setText("<html><body style='width:134px'><b>" + (earned ? "&#10003; " : "&#9675; ")
				+ achievement.getDisplayName() + "</b><br>" + achievement.getDescription()
				+ (achievement == Achievement.PARTY_CHAMPION ? " (no income bonus)" : "")
				+ "</body></html>");
			label.setForeground(earned ? ColorScheme.BRAND_ORANGE : Color.LIGHT_GRAY);
		}
		long bonus = Math.round(Achievement.bonusCount(unlocked) * RuneClickerGame.ACHIEVEMENT_BONUS_PERCENT);
		summary.setText("<html>Achievements " + total + " / " + labels.size() + "<br>Income bonus +" + bonus + "%</html>");
	}
}
