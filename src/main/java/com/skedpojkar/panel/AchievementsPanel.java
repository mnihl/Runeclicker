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
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;

/** Shows the income bonus separately from the total, which includes Party Champion. */
class AchievementsPanel extends JPanel
{
	private final AchievementManager achievements;
	private final JLabel summary = new JLabel();
	private final Map<Achievement, JLabel> labels = new EnumMap<>(Achievement.class);

	@Inject
	AchievementsPanel(AchievementManager achievements)
	{
		this.achievements = achievements;
		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		summary.setFont(summary.getFont().deriveFont(Font.BOLD, 13f));
		add(summary, BorderLayout.NORTH);

		Box list = Box.createVerticalBox();
		for (Achievement achievement : Achievement.values())
		{
			JLabel label = new JLabel();
			label.setFont(Ui.font(Font.PLAIN, 11));
			label.setBorder(BorderFactory.createEmptyBorder(3, 0, 5, 0));
			labels.put(achievement, label);
			list.add(label);
		}
		add(Ui.scroll(list), BorderLayout.CENTER);

		achievements.setChangeListener(() -> SwingUtilities.invokeLater(this::refresh));
		refresh();
	}

	void refresh()
	{
		Set<String> unlocked = achievements.getUnlocked();
		labels.forEach((achievement, label) ->
		{
			boolean earned = unlocked.contains(achievement.name());
			label.setText("<html><body style='width:134px'><b>" + (earned ? "&#10003; " : "&#9675; ")
				+ achievement.getDisplayName() + "</b><br>" + achievement.getDescription()
				+ (achievement == Achievement.PARTY_CHAMPION ? " (no income bonus)" : "")
				+ "</body></html>");
			label.setForeground(earned ? ColorScheme.BRAND_ORANGE : Color.LIGHT_GRAY);
		});
		long total = labels.keySet().stream().filter(a -> unlocked.contains(a.name())).count();
		long bonus = Math.round(Achievement.bonusCount(unlocked) * RuneClickerGame.ACHIEVEMENT_BONUS_PERCENT);
		summary.setText("<html>Achievements " + total + " / " + labels.size() + "<br>Income bonus +" + bonus + "%</html>");
	}
}
