package com.skedpojkar.clicker;

/**
 * A number shown rolling up towards its real value. A drop (spending) shows
 * at once, so the display never claims more than there is.
 */
public class RollingCounter
{
	private double from;
	private double to;
	private long startMs;
	private long durationMs;

	/** Rolls from what is shown right now to {@code target}. */
	public void rollTo(double target, long nowMs, long durationMs)
	{
		from = value(nowMs);
		to = target;
		startMs = nowMs;
		this.durationMs = target > from ? durationMs : 0;
	}

	/** Shows {@code target} at once. */
	public void jumpTo(double target)
	{
		to = target;
		durationMs = 0;
	}

	/** Where the roll is heading. */
	public double target()
	{
		return to;
	}

	public double value(long nowMs)
	{
		return isRolling(nowMs) ? from + (to - from) * Math.max(0, (nowMs - startMs) / (double) durationMs) : to;
	}

	public boolean isRolling(long nowMs)
	{
		return durationMs > 0 && nowMs < startMs + durationMs;
	}
}
