package com.skedpojkar.clicker;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RateMeterTest
{
	@Test
	public void averagesOverTheWindow()
	{
		RateMeter meter = new RateMeter(3);
		assertEquals(0, meter.perSecond(), 0);
		meter.record(100);
		assertEquals(0, meter.perSecond(), 0);
		meter.record(110);
		assertEquals(10, meter.perSecond(), 1e-9);
		meter.record(130);
		meter.record(160);
		assertEquals(20, meter.perSecond(), 1e-9); // (160 - 100) / 3
		meter.record(200);
		assertEquals(30, meter.perSecond(), 1e-9); // the oldest sample dropped out: (200 - 110) / 3
	}

	@Test
	public void clearStartsOver()
	{
		RateMeter meter = new RateMeter(5);
		meter.record(0);
		meter.record(1000);
		meter.clear();
		meter.record(5000);
		meter.record(5001);
		assertEquals(1, meter.perSecond(), 1e-9);
	}
}
