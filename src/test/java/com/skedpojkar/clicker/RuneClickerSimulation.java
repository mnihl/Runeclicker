package com.skedpojkar.clicker;

import static com.skedpojkar.clicker.RuneClickerGame.*;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.LongStream;
import org.junit.Test;

/**
 * Plays Runeclicker automatically, far faster than real time, to measure how
 * long each prestige tier takes. Use it when tuning balance numbers: change
 * a constant in {@link RuneClickerGame}, run this, read the table.
 *
 * Run the {@code main} method (Run button above it in VS Code) to print the
 * table. The same simulation also runs as a test during `./gradlew build`, as
 * a check that the game can still be completed.
 *
 * The simulated player clicks a fixed number of times per second, buys
 * whatever pays for itself fastest (if it would bring the next prestige
 * closer), and prestiges the moment it can. It ignores golden runes and the
 * Daeyalt boost, so a real attentive player is somewhat faster than this.
 */
public class RuneClickerSimulation
{
	private static final double AVERAGE_CLICK_FACTOR = 1 + CRIT_CHANCE * (CRIT_MULTIPLIER - 1);
	private static final long GIVE_UP_AFTER_SECONDS = 365L * 24 * 3600;

	public static void main(String[] args)
	{
		if (args.length > 0 && args[0].equals("fit"))
		{
			// fit <hours for the Wrath tier> <growth per tier> <clicks per second>
			System.out.println(fitLevels(Double.parseDouble(args[1]) * 3600,
				Double.parseDouble(args[2]), Integer.parseInt(args[3])));
			return;
		}
		for (int clicksPerSecond : new int[]{0, 1, 3, 6})
		{
			System.out.println(report(clicksPerSecond, 2));
		}
	}

	@Test
	public void theGameCanBeCompletedAndReportsItsPacing()
	{
		System.out.println(report(0, 2));
		System.out.println(report(3, 2));
	}

	/** A printable table of time per tier, for each of the first {@code ascensions} runs. */
	public static String report(int clicksPerSecond, int ascensions)
	{
		long[][] runs = simulate(clicksPerSecond, ascensions, 1);
		StringBuilder sb = new StringBuilder("Runeclicker pacing at " + clicksPerSecond + " clicks/s\n");
		for (int run = 0; run < runs.length; run++)
		{
			sb.append("  Run ").append(run + 1).append(run == 0 ? "" : " (attunement x" + run + ")").append('\n');
			for (int tier = 0; tier <= MAX_TIER; tier++)
			{
				assertTrue(runs[run][tier] > 0);
				sb.append(String.format("    %-7s %10s%n", RUNE_NAMES[tier], duration(runs[run][tier])));
			}
			sb.append(String.format("    %-7s %10s%n", "TOTAL", duration(LongStream.of(runs[run]).sum())));
		}
		return sb.toString();
	}

	/**
	 * Suggests a {@link RuneClickerGame#PRESTIGE_LEVELS} table: for each tier,
	 * the level whose cost takes the simulated player closest to a target time.
	 * The Wrath tier's target is {@code wrathSeconds}; each tier below it gets
	 * that divided by {@code growth} once more. Run it after changing anything
	 * that affects income, then paste the levels into RuneClickerGame.
	 */
	public static String fitLevels(double wrathSeconds, double growth, int clicksPerSecond)
	{
		StringBuilder sb = new StringBuilder("Fitted PRESTIGE_LEVELS: ");
		for (int tier = 0; tier <= MAX_TIER; tier++)
		{
			double target = wrathSeconds / Math.pow(growth, MAX_TIER - tier);
			double factor = Math.pow(PRESTIGE_TIER_FACTOR, tier);
			int low = 2;
			int high = 160;
			while (low < high)
			{
				int mid = (low + high) / 2;
				if (tierSeconds(tier, xpForLevel(mid) * factor, clicksPerSecond) < target)
				{
					low = mid + 1;
				}
				else
				{
					high = mid;
				}
			}
			// low is the first level that takes at least the target; the one below may be closer
			long above = tierSeconds(tier, xpForLevel(low) * factor, clicksPerSecond);
			long below = tierSeconds(tier, xpForLevel(low - 1) * factor, clicksPerSecond);
			int level = low > 2 && target - below < above - target ? low - 1 : low;
			sb.append(level).append(tier < MAX_TIER ? ", " : "");
		}
		return sb.toString();
	}

	/** Seconds a first-run player needs at this tier to gather {@code cost} points. */
	static long tierSeconds(int tier, double cost, int clicksPerSecond)
	{
		RuneClickerGame game = new RuneClickerGame(new Random(1));
		game.load(STATE_VERSION + "|" + tier + "|0.0|0|0|0|0|0.0|0|0|0|0|0|0|0|0|0");
		long elapsed = 0;
		while (game.getPoints() < cost && elapsed < GIVE_UP_AFTER_SECONDS)
		{
			playOneSecond(game, elapsed * 1000L, clicksPerSecond, cost);
			elapsed++;
		}
		return elapsed;
	}

	/** Clicks, collects a second of idle income and shops towards {@code goal} points. */
	private static void playOneSecond(RuneClickerGame game, long now, int clicksPerSecond, double goal)
	{
		// With no clicking at all nothing can ever be bought, so even the
		// "idle" player clicks until the first miner is running
		int clicks = clicksPerSecond == 0 && game.pointsPerSecondExpected(now) == 0 ? 1 : clicksPerSecond;
		for (int i = 0; i < clicks; i++)
		{
			game.click(now);
		}
		game.tick(now);
		shop(game, now, clicks, goal);
	}

	/**
	 * Plays through {@code ascensions} full runs. Returns, per run, the seconds
	 * spent on each tier. Every Runespan point is spent on attunement.
	 */
	public static long[][] simulate(int clicksPerSecond, int ascensions, long seed)
	{
		RuneClickerGame game = new RuneClickerGame(new Random(seed));
		long[][] seconds = new long[ascensions][MAX_TIER + 1];
		long elapsed = 0;

		while (game.getAscensions() < ascensions)
		{
			long now = elapsed * 1000L;
			int run = game.getAscensions();
			int tier = game.getTier();

			playOneSecond(game, now, clicksPerSecond, game.prestigeCost());
			if (game.prestige())
			{
				game.buyPerk(PERK_ATTUNEMENT); // false until the first ascension
			}

			seconds[run][tier]++;
			elapsed++;
			if (elapsed > GIVE_UP_AFTER_SECONDS)
			{
				throw new IllegalStateException("Still not done after a simulated year — stuck at run "
					+ (run + 1) + ", " + RUNE_NAMES[tier]);
			}
		}
		return seconds;
	}

	/** Something the shopper can buy. */
	private static final class Purchase
	{
		final Predicate<RuneClickerGame> forSale;
		final ToDoubleFunction<RuneClickerGame> cost;
		final Consumer<RuneClickerGame> buy;

		Purchase(Predicate<RuneClickerGame> forSale, ToDoubleFunction<RuneClickerGame> cost, Consumer<RuneClickerGame> buy)
		{
			this.forSale = forSale;
			this.cost = cost;
			this.buy = buy;
		}
	}

	private static final List<Purchase> PURCHASES = new ArrayList<>();

	static
	{
		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			int idx = i;
			PURCHASES.add(new Purchase(g -> g.isUpgradeUnlocked(idx), g -> g.upgradeCost(idx), g -> g.buyUpgrade(idx, 1)));
		}
		PURCHASES.add(new Purchase(g -> !g.hasAllPouches(), RuneClickerGame::nextPouchCost, RuneClickerGame::buyPouch));
		for (int i = 0; i < SYNERGY_NAMES.length; i++)
		{
			int idx = i;
			PURCHASES.add(new Purchase(g -> !g.isSynergyOwned(idx) && g.isSynergyOffered(idx),
				g -> SYNERGY_COSTS[idx], g -> g.buySynergy(idx)));
		}
		for (int i = BUILDING_UPGRADES_PER_BUILDING; i < UPGRADE_NAMES.length * BUILDING_UPGRADES_PER_BUILDING; i++)
		{
			int b = i / BUILDING_UPGRADES_PER_BUILDING;
			int k = i % BUILDING_UPGRADES_PER_BUILDING;
			PURCHASES.add(new Purchase(g -> !g.isBuildingUpgradeOwned(b, k) && g.isBuildingUpgradeOffered(b, k),
				g -> buildingUpgradeCost(b, k), g -> g.buyBuildingUpgrade(b, k)));
		}
	}

	/**
	 * Buys, repeatedly, the affordable purchase that pays for itself fastest,
	 * if it brings {@code goal} points closer. What one is worth is measured by
	 * trying it on a copy of the game, so no rules are repeated here.
	 */
	private static void shop(RuneClickerGame game, long now, int clicksPerSecond, double goal)
	{
		double clickRate = clicksPerSecond * AVERAGE_CLICK_FACTOR;
		while (game.getPoints() < goal)
		{
			double income = income(game, now, clickRate);
			// A purchase is worth it if cost / extra income is under this
			double bestPayback = income > 0 ? (goal - game.getPoints()) / income : Double.MAX_VALUE;
			String state = game.serialize();
			Purchase best = null;
			for (Purchase purchase : PURCHASES)
			{
				if (!purchase.forSale.test(game) || purchase.cost.applyAsDouble(game) > game.getPoints())
				{
					continue;
				}
				RuneClickerGame trial = new RuneClickerGame(null);
				trial.load(state);
				purchase.buy.accept(trial);
				double gain = income(trial, now, clickRate) - income;
				double payback = purchase.cost.applyAsDouble(game) / gain;
				if (gain > 0 && payback < bestPayback)
				{
					best = purchase;
					bestPayback = payback;
				}
			}
			if (best == null)
			{
				return;
			}
			best.buy.accept(game);
		}
	}

	private static double income(RuneClickerGame game, long now, double clickRate)
	{
		return game.pointsPerSecondExpected(now) + clickRate * game.pointsPerClick(now);
	}

	private static String duration(long seconds)
	{
		if (seconds < 3600)
		{
			return String.format("%dm %02ds", seconds / 60, seconds % 60);
		}
		return String.format("%dh %02dm", seconds / 3600, seconds % 3600 / 60);
	}
}
