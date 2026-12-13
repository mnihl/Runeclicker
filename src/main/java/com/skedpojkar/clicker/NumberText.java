package com.skedpojkar.clicker;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Turns Runeclicker's numbers into text for the panel. Kept apart from the
 * panel so it can be unit-tested.
 */
public final class NumberText
{
	private NumberText()
	{
	}

	/**
	 * A whole number with all its digits and thousand separators
	 * ("1,000,000"), no suffixes and no scientific notation, however large.
	 * Fractions are dropped.
	 */
	public static String format(double value)
	{
		if (Double.isNaN(value) || Double.isInfinite(value))
		{
			return String.valueOf(value);
		}
		// A long holds up to ~9.2 quintillion; prestige costs pass that after
		// a few ascensions, so bigger values go through BigInteger, which has
		// no upper limit.
		if (Math.abs(value) < Long.MAX_VALUE)
		{
			return String.format("%,d", (long) value);
		}
		return String.format("%,d", new BigDecimal(value).toBigInteger());
	}

	/** Like {@link #format}, but small values keep one decimal ("0.5", "2", "1,500"). */
	public static String formatRate(double value)
	{
		if (value >= 1_000)
		{
			return format(value);
		}
		return value == Math.floor(value)
			? String.valueOf((long) value)
			: String.format("%.1f", value);
	}

	// Short-scale names, each 1,000 times the one before, starting at a million
	private static final String[] LARGE_NAMES = {
		"million", "billion", "trillion", "quadrillion", "quintillion", "sextillion",
		"septillion", "octillion", "nonillion", "decillion", "undecillion", "duodecillion",
		"tredecillion", "quattuordecillion", "quindecillion", "sexdecillion",
		"septendecillion", "octodecillion", "novemdecillion", "vigintillion",
	};

	/**
	 * The short form for players who chose it in the config: under a million
	 * as {@link #format} gives it, above that three decimals (cut off, never
	 * rounded up) and a name ("1.234 million", "56.789 quadrillion"). Past the last name, scientific
	 * notation ("1.234e66").
	 */
	public static String formatShort(double value)
	{
		if (Double.isNaN(value) || Double.isInfinite(value) || Math.abs(value) < 1e6)
		{
			return format(value);
		}
		int group = (int) Math.floor(Math.log10(Math.abs(value)) / 3) - 2; // 0 = million
		if (group >= LARGE_NAMES.length)
		{
			return String.format(Locale.ROOT, "%.3e", value).replace("e+", "e");
		}
		double scaled = value / Math.pow(1000, group + 2);
		// Cut off, not rounded: 999,999,999 must not read as "1.000 billion"
		// and look like enough for something that costs a billion
		double cut = Math.signum(scaled) * Math.floor(Math.abs(scaled) * 1000 + 1e-9) / 1000;
		return String.format(Locale.ROOT, "%.3f %s", cut, LARGE_NAMES[group]);
	}

	/** A rough duration for countdowns: "45s", "12m", "3h 05m", "2d 4h". */
	public static String duration(double seconds)
	{
		if (Double.isNaN(seconds) || seconds < 0)
		{
			return "?";
		}
		long s = (long) Math.ceil(seconds);
		if (s < 60)
		{
			return s + "s";
		}
		if (s < 3600)
		{
			return (s / 60) + "m";
		}
		if (s < 86_400)
		{
			return String.format(Locale.ROOT, "%dh %02dm", s / 3600, s % 3600 / 60);
		}
		long days = s / 86_400;
		return days > 999 ? "ages" : days + "d " + (s % 86_400 / 3600) + "h";
	}
}
