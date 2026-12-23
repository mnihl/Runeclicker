package com.skedpojkar.clicker;

import java.util.ArrayList;
import java.util.List;

/**
 * Points earned per second over the last hour, averaged over 30-second
 * buckets, for the income graph. Fed once per game tick; not saved.
 */
public class IncomeHistory
{
	public static final int BUCKET_SECONDS = 30;
	public static final int CAPACITY = 120; // one hour

	// One entry per bucket, oldest first
	private final List<Double> rates = new ArrayList<>();
	private final List<Boolean> prestiges = new ArrayList<>();

	private double bucketStart = Double.NaN;
	private int secondsInBucket;
	private boolean prestigeInBucket;

	/** One game tick, with the lifetime points total after it. */
	public void record(double lifetimePoints)
	{
		if (Double.isNaN(bucketStart))
		{
			bucketStart = lifetimePoints;
			return;
		}
		if (++secondsInBucket < BUCKET_SECONDS)
		{
			return;
		}
		if (size() == CAPACITY)
		{
			rates.remove(0);
			prestiges.remove(0);
		}
		rates.add(Math.max(0, (lifetimePoints - bucketStart) / secondsInBucket));
		prestiges.add(prestigeInBucket);
		startBucket(lifetimePoints);
	}

	private void startBucket(double lifetimePoints)
	{
		bucketStart = lifetimePoints;
		secondsInBucket = 0;
		prestigeInBucket = false;
	}

	/** Marks the current bucket as the one a prestige happened in. */
	public void markPrestige()
	{
		prestigeInBucket = true;
	}

	/** Forgets everything, e.g. after switching characters. */
	public void clear()
	{
		rates.clear();
		prestiges.clear();
		startBucket(Double.NaN);
	}

	public int size()
	{
		return rates.size();
	}

	/** Points per second in bucket {@code i}, oldest first. */
	public double rate(int i)
	{
		return rates.get(i);
	}

	public boolean prestigeAt(int i)
	{
		return prestiges.get(i);
	}

	public double peak()
	{
		return rates.stream().mapToDouble(r -> r).max().orElse(0);
	}
}
