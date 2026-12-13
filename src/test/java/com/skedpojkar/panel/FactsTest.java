package com.skedpojkar.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

/** The facts file and its parsing. No Swing is started: only static helpers are used. */
public class FactsTest
{
	@Test
	public void commentsAndBlankLinesAreSkipped()
	{
		assertEquals(Arrays.asList("One.", "Two."),
			FactsPanel.parseFacts(Arrays.asList("# a comment", "", "  One.  ", "   ", "Two.")));
	}

	@Test
	public void theBundledFileLoads()
	{
		List<String> facts = FactsPanel.loadFacts();
		assertTrue("expected a decent pool, got " + facts.size(), facts.size() >= 20);
		for (String fact : facts)
		{
			assertFalse(fact.startsWith("#"));
			assertTrue("too long for the sidebar: " + fact, fact.length() <= 120);
		}
		assertEquals("duplicate fact", facts.size(), new HashSet<>(facts).size());
	}
}
