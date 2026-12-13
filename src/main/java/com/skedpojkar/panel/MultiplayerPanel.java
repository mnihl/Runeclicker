package com.skedpojkar.panel;

import static com.skedpojkar.clicker.NumberText.format;

import com.skedpojkar.clicker.RuneClickerGame;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import com.skedpojkar.multiplayer.PartyTicTacToe;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.util.Text;

/**
 * The Party tab: party tic-tac-toe and the Runeclicker leaderboard. Both
 * need everyone to run this plugin and be in the same RuneLite party.
 *
 * Tic-tac-toe: whoever moves first is X, the next member to move is O, and
 * anyone else watches; turns alternate and wins/draws are detected.
 */
public class MultiplayerPanel extends JPanel
{
	private final PartyTicTacToe game;
	private final PartyLeaderboard leaderboard;
	private final JLabel partyStatus = new JLabel();
	private final JLabel gameStatus = new JLabel();
	private final JLabel leaderboardLabel = new JLabel();
	private final JButton[] cells = new JButton[9];

	public MultiplayerPanel(PartyTicTacToe game, PartyLeaderboard leaderboard)
	{
		this.game = game;
		this.leaderboard = leaderboard;

		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		gameStatus.setFont(gameStatus.getFont().deriveFont(Font.BOLD));

		JPanel statusBox = new JPanel();
		statusBox.setLayout(new BoxLayout(statusBox, BoxLayout.Y_AXIS));
		statusBox.setOpaque(false);
		statusBox.add(partyStatus);
		statusBox.add(gameStatus);

		JPanel grid = new JPanel(new GridLayout(3, 3, 4, 4));
		grid.setOpaque(false);
		for (int i = 0; i < 9; i++)
		{
			final int cell = i;
			cells[i] = TttUi.createCell();
			cells[i].addActionListener(e -> onCellClicked(cell));
			grid.add(cells[i]);
		}

		JButton resetButton = new JButton("Reset board");
		resetButton.addActionListener(e -> game.sendReset());

		JButton refreshButton = new JButton("Refresh party status");
		refreshButton.addActionListener(e -> refresh());

		JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 4));
		buttons.setOpaque(false);
		buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
		buttons.add(resetButton);
		buttons.add(refreshButton);

		JLabel leaderboardHeader = new JLabel("Runeclicker leaderboard");
		leaderboardHeader.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
		leaderboardHeader.setBorder(BorderFactory.createEmptyBorder(10, 0, 2, 0));
		leaderboardHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
		leaderboardLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
		leaderboardLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel bottom = new JPanel();
		bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
		bottom.setOpaque(false);
		bottom.add(buttons);
		bottom.add(leaderboardHeader);
		bottom.add(leaderboardLabel);

		add(statusBox, BorderLayout.NORTH);
		add(TttUi.center(grid), BorderLayout.CENTER);
		add(bottom, BorderLayout.SOUTH);

		game.setBoardListener(this::refresh);
		leaderboard.setListener(this::refresh);
		refresh();
	}

	private void onCellClicked(int cell)
	{
		// Ignored by the game when it's not our turn or we're not in a party.
		// The board updates when the move echoes back from the party server,
		// so a short delay before the symbol appears is expected.
		game.sendMove(cell);
		refresh();
	}

	private void refresh()
	{
		partyStatus.setText("<html>" + game.getPartyStatus() + "</html>");
		gameStatus.setText(game.getGameStatus());

		String[] board = game.getBoard();
		for (int i = 0; i < cells.length; i++)
		{
			TttUi.setCell(cells[i], board[i]);
		}

		refreshLeaderboard();
	}

	private void refreshLeaderboard()
	{
		List<PartyLeaderboard.Row> rows = leaderboard.getRows();
		if (rows.isEmpty())
		{
			leaderboardLabel.setText(html(game.isInParty()
				? "No scores yet. Party members share theirs while logged in, every 30 s."
				: "Join a party to compare Runeclicker progress."));
			return;
		}
		StringBuilder sb = new StringBuilder();
		for (PartyLeaderboard.Row row : rows)
		{
			String tier = RuneClickerGame.RUNE_NAMES[Math.max(0, Math.min(row.getTier(), RuneClickerGame.MAX_TIER))];
			String line = row.getRank() + ". " + Text.escapeJagex(row.getName())
				+ " — " + tier + (row.getAscensions() > 0 ? " (asc. " + row.getAscensions() + ")" : "")
				+ "<br>&nbsp;&nbsp;&nbsp;" + format(row.getLifetimePoints()) + " pts";
			sb.append(row.isYou() ? "<b>" + line + "</b>" : line).append("<br>");
		}
		leaderboardLabel.setText(html(sb.toString()));
	}

	private static String html(String inner)
	{
		return "<html><body style='width:170px'>" + inner + "</body></html>";
	}
}
