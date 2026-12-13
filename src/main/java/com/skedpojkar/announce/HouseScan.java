package com.skedpojkar.announce;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Judges whether a freshly loaded area is a player-owned house, and whether
 * that house lacks the best pool or jewellery box. Fed object names as they
 * spawn; no RuneLite types, so it can be unit-tested.
 *
 * Every region load starts a scan, since any of them could be a house
 * teleport. A few ticks later the scan gives its verdict, once.
 */
public final class HouseScan
{
	/** What a finished scan found. */
	public enum Verdict
	{
		/** Still collecting objects, or no scan running. */
		PENDING,
		NOT_A_HOUSE,
		WELL_EQUIPPED,
		LACKING,
	}

	// Object names verified in-game 2026-07-18: the exit is named just
	// "Portal", and a house is full of "... space" build hotspots. Requiring
	// both is a solid house fingerprint that other instanced content won't match.
	static final String PORTAL_NAME = "Portal";
	static final String HOTSPOT_SUFFIX = " space";
	static final String ORNATE_POOL_PREFIX = "Ornate pool";
	static final String ORNATE_JEWELLERY_BOX_NAME = "Ornate jewellery box";
	/** Ticks to wait after a region load before judging what spawned. */
	static final int SETTLE_TICKS = 3;

	private boolean scanning;
	private int ticks;
	private boolean sawExitPortal;
	private boolean sawBuildHotspot;
	private boolean sawOrnatePool;
	private boolean sawOrnateJewelleryBox;
	private final Set<String> seenNames = new HashSet<>();

	/** A region load started: forget the last area and collect objects anew. */
	public void start()
	{
		scanning = true;
		ticks = 0;
		sawExitPortal = false;
		sawBuildHotspot = false;
		sawOrnatePool = false;
		sawOrnateJewelleryBox = false;
		seenNames.clear();
	}

	public boolean isScanning()
	{
		return scanning;
	}

	/** Records the name of an object that spawned while scanning. */
	public void see(String name)
	{
		if (!scanning || name == null)
		{
			return;
		}
		seenNames.add(name);
		if (PORTAL_NAME.equalsIgnoreCase(name))
		{
			sawExitPortal = true;
		}
		else if (name.endsWith(HOTSPOT_SUFFIX))
		{
			sawBuildHotspot = true;
		}
		else if (name.startsWith(ORNATE_POOL_PREFIX))
		{
			sawOrnatePool = true;
		}
		else if (ORNATE_JEWELLERY_BOX_NAME.equalsIgnoreCase(name))
		{
			sawOrnateJewelleryBox = true;
		}
	}

	/**
	 * Call once per game tick. Returns {@link Verdict#PENDING} until the area
	 * has had time to settle, then the verdict exactly once, after which the
	 * scan stops until the next {@link #start()}.
	 */
	public Verdict tick()
	{
		if (!scanning || ++ticks < SETTLE_TICKS)
		{
			return Verdict.PENDING;
		}
		scanning = false;
		if (!sawExitPortal || !sawBuildHotspot)
		{
			return Verdict.NOT_A_HOUSE;
		}
		return sawOrnatePool && sawOrnateJewelleryBox ? Verdict.WELL_EQUIPPED : Verdict.LACKING;
	}

	/** The object names seen in the current or last scan, for debug logging. */
	public Set<String> getSeenNames()
	{
		return Collections.unmodifiableSet(seenNames);
	}
}
