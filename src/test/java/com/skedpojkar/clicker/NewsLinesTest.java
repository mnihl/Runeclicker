package com.skedpojkar.clicker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import java.util.stream.Collectors;
import org.junit.Test;

public class NewsLinesTest
{
	@Test
	public void tierPrefixesGateHeadlines()
	{
		NewsLines news = NewsLines.parse(Arrays.asList(
			"# a comment", "", "Plain headline", "4|Fire headline", "12 | Blood headline", "a|b"));
		assertEquals(4, news.size());
		assertEquals(Arrays.asList("Plain headline", "a|b"), news.availableAt(0));
		assertEquals(3, news.availableAt(4).size());
		assertEquals(4, news.availableAt(14).size());
		assertTrue(news.availableAt(14).contains("Blood headline"));
	}

	@Test
	public void pickAvoidsRepeatingTheLastHeadline()
	{
		NewsLines news = NewsLines.parse(Arrays.asList("one", "two"));
		Random random = new Random(3);
		for (int i = 0; i < 20; i++)
		{
			assertNotEquals("one", news.pick(0, random, "one"));
		}
		assertNull(NewsLines.parse(Arrays.asList("5|late")).pick(0, random, null));
	}

	@Test
	public void theBundledNewsFileHasHeadlinesForEveryTier() throws Exception
	{
		try (InputStream in = NewsLines.class.getResourceAsStream("/com/skedpojkar/clicker_news.txt"))
		{
			NewsLines news = NewsLines.parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
				.lines().collect(Collectors.toList()));
			assertTrue(news.availableAt(0).size() >= 10);
			assertTrue(news.size() > news.availableAt(0).size());
		}
	}
}
