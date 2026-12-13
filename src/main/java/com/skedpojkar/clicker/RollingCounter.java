package com.skedpojkar.clicker;

/**
 * A number shown rolling smoothly towards its real value, like a counter
 * ticking up. Gains roll in over a given time; a drop (spending) shows at
 * once, so the display never claims more than there is.
 */
public class RollingCounter
{
	private double from;
	private double to;
	private long startMs;
	private long durationMs;

	/** Rolls from what is shown right now to {@code target} over {@code durationMs}. */
	public void rollTo(double target, long nowMs, long durationMs)
	{
		double shown = value(nowMs);
		if (target <= shown || durationMs <= 0)
		{
			jumpTo(target);
			return;
		}
		from = shown;
		to = target;
		startMs = nowMs;
		this.durationMs = durationMs;
	}

	/** Shows {@code target} at once. */
	public void jumpTo(double target)
	{
		from = target;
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
		if (durationMs <= 0 || nowMs >= startMs + durationMs)
		{
			return to;
		}
		double t = Math.max(0, (nowMs - startMs) / (double) durationMs);
		return from + (to - from) * t;
	}

	public boolean isRolling(long nowMs)
	{
		return durationMs > 0 && nowMs < startMs + durationMs;
	}
}
