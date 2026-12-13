package com.skedpojkar.clicker;

/**
 * Measures how fast lifetime points have been growing over the last minute,
 * clicks, golden runes and idle income together. The panel uses it to say
 * how long the next prestige will take. Feed it once per game tick.
 */
public class RateMeter
{
	private final double[] samples;
	private int next;
	private int filled;

	/** @param window how many ticks (seconds) to average over */
	public RateMeter(int window)
	{
		samples = new double[window + 1];
	}

	/** Records the lifetime total at this tick. */
	public void record(double lifetimePoints)
	{
		samples[next] = lifetimePoints;
		next = (next + 1) % samples.length;
		filled = Math.min(filled + 1, samples.length);
	}

	/** Forgets everything, e.g. after logging in as another character. */
	public void clear()
	{
		next = 0;
		filled = 0;
	}

	/** Points gained per second over the recorded window, or 0 before two samples. */
	public double perSecond()
	{
		if (filled < 2)
		{
			return 0;
		}
		int newest = (next - 1 + samples.length) % samples.length;
		int oldest = (next - filled + samples.length) % samples.length;
		return Math.max(0, (samples[newest] - samples[oldest]) / (filled - 1));
	}
}
