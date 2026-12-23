package com.skedpojkar.clicker;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The news ticker's headlines, one per line. A "4|" prefix holds a line back
 * until that rune tier. Blank lines and lines starting with # are skipped.
 */
public final class NewsLines
{
	private static final Pattern TIERED = Pattern.compile("(\\d+)\\s*\\|\\s*(.*)");

	private final List<Integer> tiers = new ArrayList<>();
	private final List<String> texts = new ArrayList<>();

	public static NewsLines parse(List<String> lines)
	{
		NewsLines news = new NewsLines();
		for (String raw : lines)
		{
			String line = raw.trim();
			if (!line.isEmpty() && !line.startsWith("#"))
			{
				Matcher tiered = TIERED.matcher(line);
				boolean hasTier = tiered.matches();
				news.tiers.add(hasTier ? Integer.parseInt(tiered.group(1)) : 0);
				news.texts.add(hasTier ? tiered.group(2) : line);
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
		return IntStream.range(0, size()).filter(i -> tiers.get(i) <= tier)
			.mapToObj(texts::get).collect(Collectors.toList());
	}

	/** A random headline for this tier, not {@code previous} if there is any other. Null when there are none. */
	public String pick(int tier, Random random, String previous)
	{
		List<String> options = availableAt(tier);
		if (options.size() > 1)
		{
			options.remove(previous);
		}
		return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
	}
}
