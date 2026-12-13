package com.skedpojkar.announce;

/**
 * Detects passing the Al Kharid toll gate from the player's position on two
 * consecutive game ticks. Plain coordinates, no RuneLite types, so it can be
 * unit-tested.
 *
 * The check is a crossing of the gate's fence line between ticks, not
 * "standing on the gate tile": running covers 2 tiles per tick, so a tile
 * check would miss crossings.
 */
public final class TollGate
{
	// The gate sits on the x=3268 fence line, gate tiles at y 3227-3228; one
	// tile of slack on each side. TODO verify in-game; adjust if the trigger
	// fires at the wrong spot or not at all.
	static final int GATE_X = 3268;
	static final int GATE_MIN_Y = 3226;
	static final int GATE_MAX_Y = 3229;

	private TollGate()
	{
	}

	/** True if moving from the previous position to the current one passed through the gate. */
	public static boolean crossed(int prevX, int prevY, int prevPlane, int curX, int curY, int curPlane)
	{
		if (prevPlane != 0 || curPlane != 0)
		{
			return false;
		}
		boolean nearGate = curY >= GATE_MIN_Y && curY <= GATE_MAX_Y
			&& prevY >= GATE_MIN_Y && prevY <= GATE_MAX_Y;
		boolean crossedLine = (prevX < GATE_X && curX >= GATE_X)
			|| (prevX >= GATE_X && curX < GATE_X);
		return nearGate && crossedLine;
	}
}
