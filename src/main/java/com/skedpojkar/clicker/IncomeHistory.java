package com.skedpojkar.clicker;

/**
 * Runeclicker income over the session for the stats graph: points earned per
 * second, averaged over 30-second buckets, the last hour of them. Buckets in
 * which a prestige happened are marked. Fed once per game tick with the
 * lifetime total; not saved.
 */
public class IncomeHistory
{
	public static final int BUCKET_SECONDS = 30;
	public static final int CAPACITY = 120; // one hour

	private final double[] rates = new double[CAPACITY];
	private final boolean[] prestiges = new boolean[CAPACITY];
	private int first;
	private int size;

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
		push(Math.max(0, (lifetimePoints - bucketStart) / secondsInBucket), prestigeInBucket);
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
		first = 0;
		size = 0;
		bucketStart = Double.NaN;
		secondsInBucket = 0;
		prestigeInBucket = false;
	}

	private void push(double rate, boolean prestige)
	{
		int slot = (first + size) % CAPACITY;
		if (size == CAPACITY)
		{
			first = (first + 1) % CAPACITY;
			slot = (first + size - 1) % CAPACITY;
		}
		else
		{
			size++;
		}
		rates[slot] = rate;
		prestiges[slot] = prestige;
	}

	public int size()
	{
		return size;
	}

	/** Points per second in bucket {@code i}, oldest first. */
	public double rate(int i)
	{
		return rates[(first + i) % CAPACITY];
	}

	public boolean prestigeAt(int i)
	{
		return prestiges[(first + i) % CAPACITY];
	}

	public double peak()
	{
		double peak = 0;
		for (int i = 0; i < size; i++)
		{
			peak = Math.max(peak, rate(i));
		}
		return peak;
	}
}
