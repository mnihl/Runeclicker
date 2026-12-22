package com.skedpojkar.panel;

import com.skedpojkar.clicker.NumberText;
import com.skedpojkar.clicker.RuneClickerGame;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.HierarchyEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import net.runelite.client.util.Text;

/** Party standings, ranked by lifetime points. */
public class LeaderboardPanel extends JPanel
{
	private final PartyLeaderboard leaderboard;
	private final JLabel standings = new JLabel();

	public LeaderboardPanel(PartyLeaderboard leaderboard)
	{
		this.leaderboard = leaderboard;
		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		JLabel title = new JLabel("Party leaderboard");
		title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
		add(title, BorderLayout.NORTH);

		standings.setVerticalAlignment(JLabel.TOP);
		standings.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
		JScrollPane scroll = new JScrollPane(standings,
			JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		add(scroll, BorderLayout.CENTER);

		// Expire stale rows even when everyone has stopped sending scores.
		Timer expiry = new Timer(15_000, e -> refresh());
		addHierarchyListener(e ->
		{
			if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0)
			{
				if (isShowing())
				{
					refresh();
					expiry.start();
				}
				else
				{
					expiry.stop();
				}
			}
		});
		leaderboard.setListener(this::refresh);
		refresh();
	}

	private void refresh()
	{
		List<PartyLeaderboard.Row> rows = leaderboard.getRows();
		StringBuilder html = new StringBuilder("<html><body style='width:134px'>");
		if (rows.isEmpty())
		{
			html.append(leaderboard.isInParty()
				? "No scores yet. Logged-in players who share their score appear here within 30 seconds."
				: "Join a party with RuneLite’s Party plugin to compare lifetime points. Everyone needs Runeclicker and the same party passphrase.");
		}
		for (PartyLeaderboard.Row row : rows)
		{
			String tier = RuneClickerGame.RUNE_NAMES[Math.max(0, Math.min(row.getTier(), RuneClickerGame.MAX_TIER))];
			String points = NumberText.format(row.getLifetimePoints());
			if (points.length() > 22)
			{
				points = NumberText.formatShort(row.getLifetimePoints());
			}
			String line = row.getRank() + ". " + Text.escapeJagex(row.getName())
				+ "<br>" + points + " pts"
				+ "<br>" + tier + (row.getAscensions() > 0 ? " (asc. " + row.getAscensions() + ")" : "");
			html.append(row.isYou() ? "<b>" + line + "</b>" : line).append("<br><br>");
		}
		standings.setText(html.append("</body></html>").toString());
	}
}
