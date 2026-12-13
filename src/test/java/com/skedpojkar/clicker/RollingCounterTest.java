package com.skedpojkar.clicker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RollingCounterTest
{
	@Test
	public void gainsRollInOverTime()
	{
		RollingCounter counter = new RollingCounter();
		counter.jumpTo(100);
		counter.rollTo(200, 0, 1000);
		assertEquals(100, counter.value(0), 1e-9);
		assertEquals(150, counter.value(500), 1e-9);
		assertEquals(200, counter.value(1000), 1e-9);
		assertTrue(counter.isRolling(999));
		assertFalse(counter.isRolling(1000));
	}

	@Test
	public void aNewTargetRollsOnFromWhatIsShown()
	{
		RollingCounter counter = new RollingCounter();
		counter.rollTo(200, 0, 1000); // from 0
		counter.rollTo(300, 500, 1000); // 100 shown at 500 ms
		assertEquals(100, counter.value(500), 1e-9);
		assertEquals(200, counter.value(1000), 1e-9);
		assertEquals(300, counter.target(), 1e-9);
	}

	@Test
	public void spendingShowsAtOnce()
	{
		RollingCounter counter = new RollingCounter();
		counter.rollTo(1000, 0, 1000);
		counter.rollTo(50, 200, 1000);
		assertEquals(50, counter.value(200), 1e-9);
		assertFalse(counter.isRolling(200));
	}
}
