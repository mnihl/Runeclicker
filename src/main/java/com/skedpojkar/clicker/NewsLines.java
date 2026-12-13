package com.skedpojkar.clicker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The headlines for Runeclicker's news ticker, read from a text file with
 * one headline per line. A line may start with a rune tier and a bar
 * ("4|...") so it only shows from that tier (4 = Fire) on. Blank lines and
 * lines starting with # are skipped.
 */
public final class NewsLines
{
	private final List<Integer> tiers = new ArrayList<>();
	private final List<String> texts = new ArrayList<>();

	public static NewsLines parse(List<String> lines)
	{
		NewsLines news = new NewsLines();
		for (String raw : lines)
		{
			String line = raw.trim();
			if (line.isEmpty() || line.startsWith("#"))
			{
				continue;
			}
			int tier = 0;
			int bar = line.indexOf('|');
			if (bar > 0)
			{
				try
				{
					tier = Integer.parseInt(line.substring(0, bar).trim());
					line = line.substring(bar + 1).trim();
				}
				catch (NumberFormatException e)
				{
					// Not a tier prefix, just a headline with a bar in it
				}
			}
			if (!line.isEmpty())
			{
				news.tiers.add(tier);
				news.texts.add(line);
			}
		}
		return news;
	}

	public int size()
	{
		return texts.size();
	}

	/** The headlines a player at this tier may see. */
	public List<String> availableAt(int tier)
	{
		List<String> out = new ArrayList<>();
		for (int i = 0; i < texts.size(); i++)
		{
			if (tiers.get(i) <= tier)
			{
				out.add(texts.get(i));
			}
		}
		return Collections.unmodifiableList(out);
	}

	/**
	 * A random headline for this tier, not the same as {@code previous} when
	 * there is any other choice. Null when there are none.
	 */
	public String pick(int tier, Random random, String previous)
	{
		List<String> options = availableAt(tier);
		if (options.isEmpty())
		{
			return null;
		}
		if (options.size() == 1)
		{
			return options.get(0);
		}
		String chosen;
		do
		{
			chosen = options.get(random.nextInt(options.size()));
		}
		while (chosen.equals(previous));
		return chosen;
	}
}
