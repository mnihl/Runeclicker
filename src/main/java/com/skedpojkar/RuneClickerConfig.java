package com.skedpojkar;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(RuneClickerConfig.GROUP)
public interface RuneClickerConfig extends Config
{
	// Original group and keys keep existing character saves and preferences accessible.
	String GROUP = "skedpojkar";

	@ConfigItem(
		keyName = "clickerShortNumbers",
		name = "Short number names",
		description = "Show large numbers as \"1.234 billion\" instead of every digit",
		position = 0
	)
	default boolean clickerShortNumbers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "clickerNews",
		name = "News ticker",
		description = "Show rune headlines below the shop",
		position = 1
	)
	default boolean clickerNews()
	{
		return true;
	}

	@ConfigItem(
		keyName = "chatMessagesEnabled",
		name = "Achievement notifications",
		description = "Show a local chat message when you unlock an achievement",
		position = 2
	)
	default boolean chatMessagesEnabled()
	{
		return true;
	}

	@ConfigItem(
		keyName = "shareClickerScore",
		name = "Share Runeclicker score",
		description = "Share your lifetime points, rune tier and ascensions with your RuneLite party",
		position = 3
	)
	default boolean shareClickerScore()
	{
		return true;
	}
}
