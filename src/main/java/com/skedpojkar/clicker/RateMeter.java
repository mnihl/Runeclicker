package com.skedpojkar.clicker;

import java.util.ArrayDeque;
import java.util.Deque;

/** How fast lifetime points grew over the last ticks, for the time-to-prestige estimate. */
public class RateMeter
{
	private final Deque<Double> samples = new ArrayDeque<>();
	private final int window;

	/** @param window how many ticks (seconds) to average over */
	public RateMeter(int window)
	{
		this.window = window;
	}

	/** Records the lifetime total at this tick. */
	public void record(double lifetimePoints)
	{
		if (samples.size() > window)
		{
			samples.removeFirst();
		}
		samples.addLast(lifetimePoints);
	}

	public void clear()
	{
		samples.clear();
	}

	/** Points gained per second over the recorded window, or 0 before two samples. */
	public double perSecond()
	{
		return samples.size() < 2 ? 0
			: Math.max(0, (samples.getLast() - samples.getFirst()) / (samples.size() - 1));
	}
}
