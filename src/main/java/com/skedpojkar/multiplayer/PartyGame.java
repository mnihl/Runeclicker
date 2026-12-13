package com.skedpojkar.multiplayer;

import java.util.Arrays;

/**
 * The shared state of one party tic-tac-toe game: board, result, and which
 * two party members are playing. No RuneLite or Swing in here, so it can be
 * unit-tested; {@link PartyTicTacToe} feeds it the party's messages.
 *
 * Every client applies the same server-ordered messages to this state, so all
 * boards agree without extra coordination. The two players are locked in by
 * the game itself: whoever makes the first move of a game is X, the next
 * different member to move is O. Anyone else in the party only watches, and
 * members joining or leaving mid-game can't swap X and O.
 *
 * Member ids are RuneLite party ids (never 0); 0 means "seat not taken yet".
 * Not thread-safe: the caller holds a lock.
 */
public final class PartyGame
{
	public static final long NO_PLAYER = 0;

	private final String[] board = new String[9];
	private String winner;
	private long xPlayer = NO_PLAYER;
	private long oPlayer = NO_PLAYER;

	/** Clears the board and frees both seats. */
	public void reset()
	{
		Arrays.fill(board, null);
		winner = null;
		xPlayer = NO_PLAYER;
		oPlayer = NO_PLAYER;
	}

	/**
	 * Applies a move by a party member. The first mover of a game takes X and
	 * the next different member takes O; after that only those two can move,
	 * in turn. Returns false (and changes nothing) for any move that isn't
	 * allowed.
	 */
	public boolean applyMove(long memberId, int cell)
	{
		if (memberId == NO_PLAYER || winner != null || cell < 0 || cell >= board.length || board[cell] != null)
		{
			return false;
		}

		String turn = TicTacToeRules.nextTurn(board);
		if (TicTacToeRules.X.equals(turn))
		{
			if (xPlayer == NO_PLAYER && memberId != oPlayer)
			{
				xPlayer = memberId;
			}
			if (memberId != xPlayer)
			{
				return false;
			}
		}
		else
		{
			if (oPlayer == NO_PLAYER && memberId != xPlayer)
			{
				oPlayer = memberId;
			}
			if (memberId != oPlayer)
			{
				return false;
			}
		}

		board[cell] = turn;
		winner = TicTacToeRules.outcome(board);
		return true;
	}

	/**
	 * Takes over another client's game state, sent so a member who joined (or
	 * reloaded the plugin) mid-game sees the same board. Only accepted when it
	 * is further along than ours, so a stale or empty copy never wipes a game.
	 * Returns false if it was ignored.
	 */
	public boolean adoptSync(String boardText, long syncX, long syncO)
	{
		String[] incoming = parseBoard(boardText);
		if (incoming == null || markCount(incoming) <= markCount(board))
		{
			return false;
		}
		System.arraycopy(incoming, 0, board, 0, board.length);
		winner = TicTacToeRules.outcome(board);
		xPlayer = syncX;
		oPlayer = syncO;
		return true;
	}

	/**
	 * A party member left: if they were playing, the game is over for
	 * everyone and the seats are freed for a new one.
	 */
	public boolean playerLeft(long memberId)
	{
		if (memberId == NO_PLAYER || (memberId != xPlayer && memberId != oPlayer))
		{
			return false;
		}
		reset();
		return true;
	}

	/** "X" or "O" for a seated player, null for anyone else (or an empty seat). */
	public String symbolOf(long memberId)
	{
		if (memberId == NO_PLAYER)
		{
			return null;
		}
		if (memberId == xPlayer)
		{
			return TicTacToeRules.X;
		}
		if (memberId == oPlayer)
		{
			return TicTacToeRules.O;
		}
		return null;
	}

	/**
	 * Whether this member may make the next move: it is their seat's turn, or
	 * the seat whose turn it is is still free and they don't hold the other.
	 */
	public boolean canMove(long memberId)
	{
		if (memberId == NO_PLAYER || winner != null)
		{
			return false;
		}
		boolean xTurn = TicTacToeRules.X.equals(TicTacToeRules.nextTurn(board));
		long seat = xTurn ? xPlayer : oPlayer;
		long other = xTurn ? oPlayer : xPlayer;
		return seat == memberId || (seat == NO_PLAYER && other != memberId);
	}

	public boolean hasMoves()
	{
		return markCount(board) > 0;
	}

	public String[] getBoard()
	{
		return board.clone();
	}

	/** "X", "O" or "draw" once the game has ended; null while playing. */
	public String getWinner()
	{
		return winner;
	}

	public String nextTurn()
	{
		return TicTacToeRules.nextTurn(board);
	}

	public long getXPlayer()
	{
		return xPlayer;
	}

	public long getOPlayer()
	{
		return oPlayer;
	}

	/** The board as 9 characters, row by row: X, O or '.' for empty. */
	public String boardText()
	{
		StringBuilder sb = new StringBuilder(board.length);
		for (String cell : board)
		{
			sb.append(cell == null ? '.' : cell.charAt(0));
		}
		return sb.toString();
	}

	/** Parses {@link #boardText()} output; null if it isn't a valid board. */
	static String[] parseBoard(String text)
	{
		if (text == null || text.length() != 9)
		{
			return null;
		}
		String[] parsed = new String[9];
		for (int i = 0; i < 9; i++)
		{
			char c = text.charAt(i);
			if (c == 'X' || c == 'O')
			{
				parsed[i] = String.valueOf(c);
			}
			else if (c != '.')
			{
				return null;
			}
		}
		return parsed;
	}

	private static int markCount(String[] cells)
	{
		int count = 0;
		for (String cell : cells)
		{
			if (cell != null)
			{
				count++;
			}
		}
		return count;
	}
}
