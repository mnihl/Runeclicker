package com.skedpojkar.panel;

import com.skedpojkar.clicker.NumberText;
import com.skedpojkar.clicker.RuneClickerGame;
import com.skedpojkar.multiplayer.ClickerLeaderboard;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.HierarchyEvent;
import java.util.List;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.client.util.Text;

/** Party standings, ranked by lifetime points. */
class LeaderboardPanel extends JPanel
{
	private final PartyLeaderboard leaderboard;
	private final JLabel standings = new JLabel();

	@Inject
	LeaderboardPanel(PartyLeaderboard leaderboard)
	{
		this.leaderboard = leaderboard;
		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		JLabel title = new JLabel("Party leaderboard");
		title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
		add(title, BorderLayout.NORTH);

		standings.setVerticalAlignment(JLabel.TOP);
		standings.setFont(Ui.font(Font.PLAIN, 11));
		add(Ui.scroll(standings), BorderLayout.CENTER);

		// Expire stale rows even when everyone has stopped sending scores.
		Timer expiry = new Timer(15_000, e -> refresh());
		addHierarchyListener(e ->
		{
			if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0)
			{
				return;
			}
			if (isShowing())
			{
				refresh();
				expiry.start();
			}
			else
			{
				expiry.stop();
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
		int rank = 0;
		for (PartyLeaderboard.Row row : rows)
		{
			ClickerLeaderboard.Score score = row.getScore();
			String points = NumberText.format(score.getLifetimePoints());
			if (points.length() > 22)
			{
				points = NumberText.formatShort(score.getLifetimePoints());
			}
			// The tier comes from another client, so don't trust its range
			String rune = RuneClickerGame.RUNE_NAMES[Math.max(0, Math.min(score.getTier(), RuneClickerGame.MAX_TIER))];
			String line = ++rank + ". " + Text.escapeJagex(row.getName()) + "<br>" + points + " pts<br>" + rune
				+ (score.getAscensions() > 0 ? " (asc. " + score.getAscensions() + ")" : "");
			html.append(row.isYou() ? "<b>" + line + "</b>" : line).append("<br><br>");
		}
		standings.setText(html.append("</body></html>").toString());
	}
}
