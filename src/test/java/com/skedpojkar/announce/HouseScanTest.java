package com.skedpojkar.announce;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HouseScanTest
{
	/** Ticks the scan until it gives its verdict. */
	private static HouseScan.Verdict settle(HouseScan scan)
	{
		for (int i = 1; i < HouseScan.SETTLE_TICKS; i++)
		{
			assertEquals(HouseScan.Verdict.PENDING, scan.tick());
		}
		return scan.tick();
	}

	private static HouseScan houseWith(String... furniture)
	{
		HouseScan scan = new HouseScan();
		scan.start();
		scan.see("Portal");
		scan.see("Chair space");
		for (String name : furniture)
		{
			scan.see(name);
		}
		return scan;
	}

	@Test
	public void aHouseWithoutTheBestPoolOrBoxIsLacking()
	{
		assertEquals(HouseScan.Verdict.LACKING, settle(houseWith()));
		assertEquals(HouseScan.Verdict.LACKING, settle(houseWith("Ornate pool of Rejuvenation")));
		assertEquals(HouseScan.Verdict.LACKING, settle(houseWith("Ornate jewellery box")));
	}

	@Test
	public void aHouseWithBothIsWellEquipped()
	{
		assertEquals(HouseScan.Verdict.WELL_EQUIPPED,
			settle(houseWith("Ornate pool of Rejuvenation", "Ornate jewellery box")));
	}

	@Test
	public void aPortalAloneIsNotAHouse()
	{
		HouseScan scan = new HouseScan();
		scan.start();
		scan.see("Portal");
		assertEquals(HouseScan.Verdict.NOT_A_HOUSE, settle(scan));
	}

	@Test
	public void hotspotsWithoutTheExitPortalAreNotAHouse()
	{
		HouseScan scan = new HouseScan();
		scan.start();
		scan.see("Chair space");
		assertEquals(HouseScan.Verdict.NOT_A_HOUSE, settle(scan));
	}

	@Test
	public void theVerdictComesOnceUntilTheNextRegionLoad()
	{
		HouseScan scan = houseWith();
		settle(scan);
		assertFalse(scan.isScanning());
		assertEquals(HouseScan.Verdict.PENDING, scan.tick());
		scan.see("Portal");
		assertTrue(scan.getSeenNames().contains("Chair space"));

		scan.start();
		assertTrue(scan.isScanning());
		assertTrue(scan.getSeenNames().isEmpty());
	}

	@Test
	public void nothingIsCollectedWithoutAScan()
	{
		HouseScan scan = new HouseScan();
		scan.see("Portal");
		assertTrue(scan.getSeenNames().isEmpty());
		assertEquals(HouseScan.Verdict.PENDING, scan.tick());
	}
}
