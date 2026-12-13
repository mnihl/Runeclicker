package com.skedpojkar.announce;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TollGateTest
{
	private static final int X = TollGate.GATE_X;
	private static final int Y = 3227;

	@Test
	public void walkingThroughEitherWayCounts()
	{
		assertTrue(TollGate.crossed(X - 1, Y, 0, X, Y, 0));
		assertTrue(TollGate.crossed(X, Y, 0, X - 1, Y, 0));
	}

	@Test
	public void runningTwoTilesPastTheLineCounts()
	{
		assertTrue(TollGate.crossed(X - 1, Y, 0, X + 1, Y, 0));
		assertTrue(TollGate.crossed(X + 1, Y + 1, 0, X - 1, Y, 0));
	}

	@Test
	public void standingStillOrWalkingAlongsideDoesNot()
	{
		assertFalse(TollGate.crossed(X - 1, Y, 0, X - 1, Y, 0));
		assertFalse(TollGate.crossed(X, Y, 0, X + 1, Y, 0));
		assertFalse(TollGate.crossed(X - 3, Y, 0, X - 2, Y, 0));
	}

	@Test
	public void crossingTheFenceLineAwayFromTheGateDoesNot()
	{
		assertFalse(TollGate.crossed(X - 1, TollGate.GATE_MAX_Y + 1, 0, X, TollGate.GATE_MAX_Y + 1, 0));
		assertFalse(TollGate.crossed(X - 1, TollGate.GATE_MIN_Y - 1, 0, X, TollGate.GATE_MIN_Y - 1, 0));
	}

	@Test
	public void otherFloorsDoNot()
	{
		assertFalse(TollGate.crossed(X - 1, Y, 1, X, Y, 1));
		assertFalse(TollGate.crossed(X - 1, Y, 0, X, Y, 1));
	}
}
