package com.skedpojkar.clicker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class NumberTextTest
{
	/**
	 * The thousand separator depends on the computer's language settings
	 * (a comma in English, a space in Swedish), so the tests compare digits only.
	 */
	private static String digits(String text)
	{
		return text.replaceAll("[^0-9]", "");
	}

	@Test
	public void wholeNumbersKeepAllTheirDigits()
	{
		assertEquals("0", NumberText.format(0));
		assertEquals("999", NumberText.format(999));
		assertEquals("1234567", digits(NumberText.format(1_234_567)));
		assertEquals(9, NumberText.format(1_234_567).length()); // two separators
	}

	@Test
	public void fractionsAreDropped()
	{
		assertEquals("12", NumberText.format(12.9));
	}

	@Test
	public void numbersBeyondALongStillShowFullDigits()
	{
		// 2^70 is exact as a double and far above Long.MAX_VALUE (~9.2e18)
		String text = NumberText.format(Math.pow(2, 70));
		assertEquals("1180591620717411303424", digits(text));
		assertFalse(text.contains("e"));
		assertFalse(text.contains("E"));
	}

	@Test
	public void theLastAscensionCostsAreReadable()
	{
		// The final Ascend cost after three ascensions, about 1.15e19
		String text = NumberText.format(Math.floor(9.18e16 * 125));
		assertEquals(20, digits(text).length());
	}

	@Test
	public void smallRatesKeepOneDecimal()
	{
		assertEquals("2", NumberText.formatRate(2));
		assertEquals("5", digits(NumberText.formatRate(0.5)).substring(1));
		assertEquals("1500", digits(NumberText.formatRate(1_500)));
	}

	@Test
	public void shortNamesStartAtAMillion()
	{
		assertEquals(NumberText.format(999_999), NumberText.formatShort(999_999));
		assertEquals("1.000 million", NumberText.formatShort(1_000_000));
		assertEquals("1.234 million", NumberText.formatShort(1_234_567));
		assertEquals("12.345 billion", NumberText.formatShort(12_345_678_901d));
		assertEquals("100.000 quadrillion", NumberText.formatShort(1e17));
	}

	@Test
	public void shortNamesNeverRoundUp()
	{
		// Rounding up would show more than you have
		assertEquals("999.999 million", NumberText.formatShort(999_999_999));
		assertEquals("1.999 billion", NumberText.formatShort(1_999_999_999));
	}

	@Test
	public void shortNamesFallBackToScientificPastTheLastName()
	{
		assertEquals("1.000 vigintillion", NumberText.formatShort(1e63));
		assertEquals("1.500e66", NumberText.formatShort(1.5e66));
	}

	@Test
	public void durationsAreRough()
	{
		assertEquals("0s", NumberText.duration(0));
		assertEquals("45s", NumberText.duration(44.2));
		assertEquals("12m", NumberText.duration(12 * 60 + 30));
		assertEquals("3h 05m", NumberText.duration(3 * 3600 + 5 * 60));
		assertEquals("2d 4h", NumberText.duration(2 * 86_400 + 4 * 3600));
		assertEquals("ages", NumberText.duration(1e12));
		assertEquals("?", NumberText.duration(Double.NaN));
	}
}
