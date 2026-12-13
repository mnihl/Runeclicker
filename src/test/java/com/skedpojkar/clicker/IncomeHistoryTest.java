package com.skedpojkar.clicker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class IncomeHistoryTest
{
	/** Feeds whole buckets earning {@code perSecond}, starting at {@code lifetime}. */
	private static double feed(IncomeHistory history, double lifetime, double perSecond, int buckets)
	{
		for (int s = 0; s < buckets * IncomeHistory.BUCKET_SECONDS; s++)
		{
			lifetime += perSecond;
			history.record(lifetime);
		}
		return lifetime;
	}

	@Test
	public void averagesEachBucket()
	{
		IncomeHistory history = new IncomeHistory();
		history.record(0); // the baseline
		double lifetime = feed(history, 0, 10, 2);
		history.markPrestige();
		feed(history, lifetime, 40, 1);
		assertEquals(3, history.size());
		assertEquals(10, history.rate(0), 1e-9);
		assertEquals(40, history.rate(2), 1e-9);
		assertFalse(history.prestigeAt(1));
		assertTrue(history.prestigeAt(2));
		assertEquals(40, history.peak(), 1e-9);
	}

	@Test
	public void keepsTheLastHour()
	{
		IncomeHistory history = new IncomeHistory();
		history.record(0);
		double lifetime = feed(history, 0, 1, IncomeHistory.CAPACITY);
		feed(history, lifetime, 5, 3);
		assertEquals(IncomeHistory.CAPACITY, history.size());
		assertEquals(1, history.rate(0), 1e-9);
		assertEquals(5, history.rate(IncomeHistory.CAPACITY - 1), 1e-9);
		assertEquals(1, history.rate(IncomeHistory.CAPACITY - 4), 1e-9);
	}

	@Test
	public void clearStartsOver()
	{
		IncomeHistory history = new IncomeHistory();
		history.record(0);
		feed(history, 0, 3, 2);
		history.clear();
		assertEquals(0, history.size());
		assertEquals(0, history.peak(), 1e-9);
	}
}
