package com.skedpojkar.clicker;

import java.math.BigDecimal;
import java.util.Locale;

/** Turns Runeclicker's numbers into text. */
public final class NumberText
{
	// Short-scale names, each 1,000 times the one before
	private static final String[] LARGE_NAMES = {
		"million", "billion", "trillion", "quadrillion", "quintillion", "sextillion",
		"septillion", "octillion", "nonillion", "decillion", "undecillion", "duodecillion",
		"tredecillion", "quattuordecillion", "quindecillion", "sexdecillion",
		"septendecillion", "octodecillion", "novemdecillion", "vigintillion",
	};

	private NumberText()
	{
	}

	/** A whole number with all its digits and thousand separators, however large. Fractions are dropped. */
	public static String format(double value)
	{
		// Through BigInteger, because late prestige costs don't fit in a long
		return Double.isFinite(value)
			? String.format("%,d", new BigDecimal(value).toBigInteger())
			: String.valueOf(value);
	}

	/** Like {@link #format}, but small values keep one decimal ("0.5", "2", "1,500"). */
	public static String formatRate(double value)
	{
		return value >= 1_000 || value == Math.floor(value) ? format(value) : String.format("%.1f", value);
	}

	/** Like {@link #format} below a million; above it "1.234 million", and past the last name "1.234e66". */
	public static String formatShort(double value)
	{
		if (!Double.isFinite(value) || Math.abs(value) < 1e6)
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
			return s / 60 + "m";
		}
		if (s < 86_400)
		{
			return String.format(Locale.ROOT, "%dh %02dm", s / 3600, s % 3600 / 60);
		}
		long days = s / 86_400;
		return days > 999 ? "ages" : days + "d " + s % 86_400 / 3600 + "h";
	}
}
