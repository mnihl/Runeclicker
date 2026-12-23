package com.skedpojkar.panel;

// Brings the game's constants (RUNE_NAMES, UPGRADE_NAMES, ...) into scope by bare name
import static com.skedpojkar.clicker.RuneClickerGame.*;

import com.google.common.io.Resources;
import com.google.common.primitives.Longs;
import com.skedpojkar.RuneClickerConfig;
import com.skedpojkar.achievements.Achievement;
import com.skedpojkar.achievements.AchievementManager;
import com.skedpojkar.clicker.IncomeHistory;
import com.skedpojkar.clicker.NewsLines;
import com.skedpojkar.clicker.NumberText;
import com.skedpojkar.clicker.RateMeter;
import com.skedpojkar.clicker.RollingCounter;
import com.skedpojkar.clicker.RuneClickerGame;
import com.skedpojkar.multiplayer.PartyLeaderboard;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * The Play tab: draws a {@link RuneClickerGame}, forwards clicks to it and
 * saves it per character. Income only accrues while logged in.
 */
@Slf4j
class RuneClickerPanel extends JPanel
{
	private static final String STATE_KEY = "runeClicker";
	private static final String LEGACY_COOKIE_KEY = "cookieCount";
	/** Where an unreadable save is copied before a fresh one replaces it. */
	private static final String CORRUPT_BACKUP_KEY = "runeClickerCorruptBackup";

	private static final int[] RUNE_ITEM_IDS = {
		ItemID.AIRRUNE, ItemID.MINDRUNE, ItemID.WATERRUNE, ItemID.EARTHRUNE,
		ItemID.FIRERUNE, ItemID.BODYRUNE, ItemID.COSMICRUNE, ItemID.CHAOSRUNE,
		ItemID.ASTRALRUNE, ItemID.NATURERUNE, ItemID.LAWRUNE, ItemID.DEATHRUNE,
		ItemID.BLOODRUNE, ItemID.SOULRUNE, ItemID.WRATHRUNE,
	};

	// Shop row icons (item sprites). Some are stand-ins: the Wicked hood and
	// Wizard Finix are RS3 flavor with no OSRS item, so mystic hat / air staff.
	private static final int[] UPGRADE_ICON_IDS = {
		ItemID.AIR_TALISMAN, ItemID.BLANKRUNE, ItemID.BLANKRUNE_HIGH,
		ItemID.ABYSSAL_WHIP, ItemID.LAWRUNE, ItemID.MYSTIC_HAT,
		ItemID.JEWL_RUNERUNNING_BRACELET_5, ItemID.BLOOD_ESSENCE_INACTIVE, ItemID.HAT_OF_THE_EYE,
		ItemID.SKILLCAPE_RUNECRAFTING,
	};
	private static final int[] POUCH_ICON_IDS = {
		ItemID.RCU_POUCH_SMALL, ItemID.RCU_POUCH_MEDIUM, ItemID.RCU_POUCH_LARGE,
		ItemID.RCU_POUCH_GIANT, ItemID.RCU_POUCH_COLOSSAL,
	};
	private static final int[] PERK_ICON_IDS = {
		ItemID.STAFF_OF_AIR, ItemID.RCU_POUCH_GIANT, ItemID.ASTRALRUNE,
		ItemID.MOTHERLODE_NUGGET, ItemID.SOULRUNE, ItemID.RCU_INSTRUCTION_BOOK, ItemID.BLANKRUNE,
	};
	// The talisman row's icon follows the tier. Not every rune has a talisman
	// in OSRS (astral/blood/soul/wrath) — the elemental talisman stands in.
	private static final int[] TALISMAN_ICON_IDS = {
		ItemID.AIR_TALISMAN, ItemID.MIND_TALISMAN, ItemID.WATER_TALISMAN,
		ItemID.EARTH_TALISMAN, ItemID.FIRE_TALISMAN, ItemID.BODY_TALISMAN,
		ItemID.COSMIC_TALISMAN, ItemID.CHAOS_TALISMAN, ItemID.ELEMENTAL_TALISMAN,
		ItemID.NATURE_TALISMAN, ItemID.LAW_TALISMAN, ItemID.DEATH_TALISMAN,
		ItemID.ELEMENTAL_TALISMAN, ItemID.ELEMENTAL_TALISMAN, ItemID.ELEMENTAL_TALISMAN,
	};

	// In game ticks of 1 s
	private static final int AUTOSAVE_EVERY_TICKS = 10;
	private static final int SHARE_SCORE_EVERY_TICKS = 30;
	private static final int NEWS_EVERY_TICKS = 20;
	private static final NewsLines NEWS = loadNews();

	private static final Color AFFORDABLE = new Color(110, 220, 120);
	private static final Color UNAFFORDABLE = new Color(235, 105, 95);
	private static final Color DIMMED = new Color(140, 140, 140);
	private static final Color DARK = new Color(215, 70, 120);
	private static final int SHOP_ICON_SIZE = 22;
	/** The counters shrink their font to stay this narrow as numbers grow. */
	private static final int FIT_WIDTH = 198;

	private final RuneClickerConfig config;
	private final ConfigManager configManager;
	private final Client client;
	private final ItemManager itemManager;
	private final AchievementManager achievements;
	private final PartyLeaderboard leaderboard;

	private final Random random = new Random();
	private final RuneClickerGame game = new RuneClickerGame(random);
	/** Gains over the last minute, for the time-to-prestige estimate. */
	private final RateMeter rateMeter = new RateMeter(60);
	private final IncomeHistory incomeHistory = new IncomeHistory();
	/** The points shown, rolling smoothly towards the real total. */
	private final RollingCounter shownPoints = new RollingCounter();

	private boolean loggedIn;
	private long nextGoldenAtMs;
	private long goldenVisibleUntilMs;
	private boolean darkShowing;
	private int ticksSinceSave;
	private int ticksSinceShare;
	private int ticksSinceNews;
	private String headline;
	private int runeIconTier = -1;

	private final Timer tickTimer = new Timer(1000, e -> tick());
	private final Timer counterTimer = new Timer(50, e -> updatePointsLabel());

	private final RuneButton runeButton = new RuneButton(this::onRuneClicked);
	private final RuneStage stage = new RuneStage(runeButton, random, this::onGoldenClicked);
	private final JLabel statusLabel = label(Font.BOLD, 11);
	private final JLabel pointsLabel = label(Font.BOLD, 15);
	private final JLabel rateLabel = label(Font.PLAIN, 12);
	private final PrestigeBar prestigeBar = new PrestigeBar();
	private final JButton prestigeButton = new JButton();
	private final NewsTicker newsTicker = new NewsTicker();
	private final Color normalText = pointsLabel.getForeground();

	private final Box shop = Box.createVerticalBox();
	private final List<ShopRow> allShopRows = new ArrayList<>();
	private final BuildingStrip buildingStrip = new BuildingStrip(UPGRADE_NAMES);
	private final ShopSection upgradeSection;
	private final ShopRow[] upgradeRows = new ShopRow[UPGRADE_NAMES.length];
	private final JLabel lockedHintLabel = label(Font.PLAIN, 11);
	private final ShopRow pouchRow;
	private final ShopRow daeyaltRow;
	private final ShopSection buildingUpgradeSection;
	private final ShopRow[][] buildingUpgradeRows = new ShopRow[UPGRADE_NAMES.length][BUILDING_UPGRADES_PER_BUILDING];
	private final ShopSection synergySection;
	private final ShopRow[] synergyRows = new ShopRow[SYNERGY_NAMES.length];
	private final ShopSection perkSection;
	private final ShopRow[] perkRows = new ShopRow[PERK_NAMES.length];
	private final IncomeGraph incomeGraph = new IncomeGraph(incomeHistory);
	private final JLabel statsLabel = label(Font.PLAIN, 11);

	@Inject
	RuneClickerPanel(RuneClickerConfig config, ConfigManager configManager, Client client,
		ItemManager itemManager, AchievementManager achievements, PartyLeaderboard leaderboard)
	{
		this.config = config;
		this.configManager = configManager;
		this.client = client;
		this.itemManager = itemManager;
		this.achievements = achievements;
		this.leaderboard = leaderboard;

		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		// Top: the rune on its stage, counters, and the way to the next prestige
		statusLabel.setForeground(Ui.GOLD);
		pointsLabel.setHorizontalAlignment(SwingConstants.CENTER);
		rateLabel.setHorizontalAlignment(SwingConstants.CENTER);
		prestigeButton.addActionListener(e -> onPrestige());
		// The fixed-width sidebar must never be widened: that resizes the client
		Ui.fixSize(prestigeButton, 200, 42);
		Box top = Box.createVerticalBox();
		for (JComponent c : new JComponent[]{stage, statusLabel, pointsLabel, rateLabel, prestigeBar, prestigeButton})
		{
			c.setAlignmentX(Component.CENTER_ALIGNMENT);
			top.add(c);
		}
		top.add(Box.createVerticalStrut(6), 4);
		top.add(Box.createVerticalStrut(4), 6);

		// Middle: the shop
		for (int i = 1; i < UPGRADE_NAMES.length; i++)
		{
			AsyncBufferedImage icon = itemManager.getImage(UPGRADE_ICON_IDS[i]);
			buildingStrip.setIcon(i, icon);
			icon.onLoaded(buildingStrip::repaint);
		}
		addToShop(buildingStrip);
		shop.add(Box.createVerticalStrut(4));
		upgradeSection = new ShopSection(0);
		Arrays.setAll(upgradeRows, i -> new ShopRow(UPGRADE_ICON_IDS[i], e -> act(() -> game.buyUpgrade(i,
			(e.getModifiers() & ActionEvent.CTRL_MASK) != 0 ? Integer.MAX_VALUE
				: (e.getModifiers() & ActionEvent.SHIFT_MASK) != 0 ? BULK_BUY_COUNT : 1) > 0)));
		for (ShopRow row : upgradeRows)
		{
			row.button.setToolTipText("<html>Shift-click: buy up to " + BULK_BUY_COUNT
				+ "<br>Ctrl-click: buy as many as you can afford</html>");
		}
		lockedHintLabel.setForeground(Color.GRAY);
		lockedHintLabel.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));
		addToShop(lockedHintLabel);
		pouchRow = new ShopRow(POUCH_ICON_IDS[0], e -> act(game::buyPouch));
		daeyaltRow = new ShopRow(ItemID.DAEYALT_SHARD, e -> act(() -> game.isDaeyaltOwned()
			? game.activateDaeyalt(System.currentTimeMillis()) : game.buyDaeyalt()));

		// One-off purchases: a row only shows while it can be bought, and owned
		// ones are counted in the header
		buildingUpgradeSection = new ShopSection(8);
		for (int b = 1; b < UPGRADE_NAMES.length; b++)
		{
			final int building = b;
			Arrays.setAll(buildingUpgradeRows[b], k -> new ShopRow(UPGRADE_ICON_IDS[building],
				e -> act(() -> game.buyBuildingUpgrade(building, k))));
		}
		synergySection = new ShopSection(8);
		Arrays.setAll(synergyRows, i -> new ShopRow(UPGRADE_ICON_IDS[i == SYNERGY_CLICK ? 0 : SYNERGY_TARGETS[i]],
			e -> act(() -> game.buySynergy(i))));
		perkSection = new ShopSection(8);
		Arrays.setAll(perkRows, i -> new ShopRow(PERK_ICON_IDS[i], e -> act(() -> game.buyPerk(i))));

		incomeGraph.setToolTipText("<html>Points per second, averaged over 30 s, on a log scale.<br>"
			+ "Gold lines: prestiges. Not saved; starts again when you log in.</html>");
		shop.add(Box.createVerticalStrut(10));
		addToShop(incomeGraph);
		statsLabel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
		addToShop(statsLabel);

		JButton helpButton = new JButton("Help");
		helpButton.addActionListener(e -> JOptionPane.showMessageDialog(this,
			"Click the rune to earn points. Buy talismans for stronger clicks\n"
			+ "and buildings for steady income while logged in.\n\n"
			+ "Shift-click Buy for up to " + BULK_BUY_COUNT + " at once. Ctrl-click to buy the maximum.\n"
			+ "Catch golden runes for rewards. Dark runes can help or hurt.\n\n"
			+ "Prestige to advance from Air to Wrath, then ascend for permanent perks.\n"
			+ "Your progress saves automatically for each character.",
			"How to play Runeclicker", JOptionPane.INFORMATION_MESSAGE));

		JButton resetButton = new JButton("Reset progress");
		resetButton.setToolTipText("Wipe this character's Runeclicker progress (achievements kept)");
		resetButton.addActionListener(e -> onResetProgress());
		JPanel buttons = new JPanel(new BorderLayout());
		buttons.setOpaque(false);
		buttons.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
		buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		buttons.add(helpButton, BorderLayout.WEST);
		buttons.add(resetButton, BorderLayout.EAST);
		addToShop(buttons);

		add(top, BorderLayout.NORTH);
		add(Ui.scroll(shop), BorderLayout.CENTER);
		add(newsTicker, BorderLayout.SOUTH);

		scheduleNextGolden();
		refresh();
		tickTimer.start();
	}

	/** Saves and stops every timer, so a restarted plugin doesn't leave two panels saving over each other. */
	void shutDown()
	{
		tickTimer.stop();
		counterTimer.stop();
		runeButton.stop();
		stage.stop();
		newsTicker.stop();
		saveState();
	}

	// ---- Shop building blocks ----

	private static JLabel label(int style, int size)
	{
		JLabel label = new JLabel();
		label.setFont(Ui.font(style, size));
		return label;
	}

	private void addToShop(JComponent c)
	{
		c.setAlignmentX(Component.LEFT_ALIGNMENT);
		shop.add(c);
	}

	/** A foldable shop section's header: click it to show or hide its rows. */
	private final class ShopSection
	{
		final JLabel header = label(Font.BOLD, 12);
		boolean expanded = true;

		ShopSection(int topGap)
		{
			header.setBorder(BorderFactory.createEmptyBorder(topGap, 0, 2, 0));
			header.setCursor(new Cursor(Cursor.HAND_CURSOR));
			header.addMouseListener(new MouseAdapter()
			{
				@Override
				public void mouseClicked(MouseEvent e)
				{
					expanded = !expanded;
					refreshUi();
				}
			});
			addToShop(header);
		}

		/** "▼ title", plus how many rows are waiting while it's folded. */
		void set(String title, int toBuy, String tooltip)
		{
			header.setText(html((expanded ? "▼ " : "▶ ") + title
				+ (!expanded && toBuy > 0 ? " (" + toBuy + " to buy)" : "")));
			header.setToolTipText(tooltip);
		}

		String foldHint()
		{
			return expanded ? "Click to collapse" : "Click to expand";
		}
	}

	/** One shop row: an item icon, a two-line description and a Buy button. */
	private final class ShopRow
	{
		final JLabel icon = new JLabel();
		final JLabel label = label(Font.PLAIN, 12);
		final JButton button = new JButton("Buy");
		final JPanel panel = new JPanel(new BorderLayout(4, 0));
		int iconItemId = -1;

		ShopRow(int iconItemId, ActionListener onBuy)
		{
			icon.setPreferredSize(new Dimension(SHOP_ICON_SIZE + 2, SHOP_ICON_SIZE + 2));
			setIcon(iconItemId);
			button.setMargin(new Insets(2, 6, 2, 6));
			button.addActionListener(onBuy);
			panel.setOpaque(false);
			panel.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
			panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
			panel.add(icon, BorderLayout.WEST);
			panel.add(label, BorderLayout.CENTER);
			panel.add(button, BorderLayout.EAST);
			addToShop(panel);
			allShopRows.add(this);
		}

		void setIcon(int itemId)
		{
			if (itemId == iconItemId)
			{
				return;
			}
			iconItemId = itemId;
			whenLoaded(itemId, img -> icon.setIcon(new ImageIcon(
				img.getScaledInstance(SHOP_ICON_SIZE, SHOP_ICON_SIZE, Image.SCALE_SMOOTH))));
		}

		/** Fills the row; its text is dimmed unless {@code bright}. */
		void set(String text, String tooltip, boolean buyable, boolean bright)
		{
			label.setText(html(text));
			label.setToolTipText("<html>" + tooltip + "</html>");
			label.setForeground(bright ? normalText : DIMMED);
			button.setEnabled(buyable);
		}

		/** Fills the row for something sold for points: the cost follows the text. */
		void offer(String text, double cost, String tooltip)
		{
			boolean affordable = game.getPoints() >= cost;
			Color color = affordable ? AFFORDABLE : UNAFFORDABLE;
			set(text + String.format("<font color='#%06x'>Cost: ", color.getRGB() & 0xffffff) + format(cost) + "</font>",
				tooltip, affordable, affordable);
		}
	}

	/** Uses an item's sprite now, and again once it has really loaded. */
	private void whenLoaded(int itemId, Consumer<AsyncBufferedImage> use)
	{
		AsyncBufferedImage img = itemManager.getImage(itemId);
		use.accept(img);
		img.onLoaded(() -> use.accept(img));
	}

	// ---- Loading and saving (the format itself lives in RuneClickerGame) ----

	/** The RS profile key whose state is currently loaded in memory. */
	private String loadedProfileKey;

	/** The key whose in-memory state represents real progress (guards against
	 * a transient null read wiping a character during login). */
	private String stateOwnerKey;

	/**
	 * True while actually in the game world. The profile key alone is NOT a
	 * login check — RuneLite keeps the last character's key after logout, so
	 * the game state must be consulted too. LOADING counts as playing (it
	 * flickers on every region crossing mid-session).
	 */
	private boolean isPlaying()
	{
		GameState gs = client.getGameState();
		return (gs == GameState.LOGGED_IN || gs == GameState.LOADING)
			&& configManager.getRSProfileKey() != null;
	}

	/** Reloads state for the current character. Called on login/account switch. */
	void refresh()
	{
		loggedIn = isPlaying();
		if (loggedIn)
		{
			loadedProfileKey = configManager.getRSProfileKey();
			loadState();
			rateMeter.clear();
			incomeHistory.clear();
			shownPoints.jumpTo(game.getPoints());
			updateAchievementBonus();
			// Share the freshly loaded score on the next tick
			ticksSinceShare = SHARE_SCORE_EVERY_TICKS - 1;
			nextHeadline();
		}
		refreshUi();
	}

	private void loadState()
	{
		String stored = configManager.getRSProfileConfiguration(RuneClickerConfig.GROUP, STATE_KEY);
		if (stored == null)
		{
			// A missing save for a profile we already hold real progress for is
			// almost certainly a transient read failure during login — keep the
			// in-memory state instead of wiping it with a fresh one
			if (loadedProfileKey != null && loadedProfileKey.equals(stateOwnerKey) && game.hasProgress())
			{
				log.warn("Saved Runeclicker state missing for profile {} but in-memory progress exists — keeping it", loadedProfileKey);
				saveState();
				return;
			}
			// INFO on purpose: fresh-state initialization is the prime suspect in
			// "my progress was wiped" reports — this line makes them diagnosable
			log.info("No saved Runeclicker state for profile {}, starting fresh", loadedProfileKey);
			migrateFromCookies();
			stateOwnerKey = loadedProfileKey;
			return;
		}

		if (!game.load(stored))
		{
			// The next autosave overwrites the unreadable save, so keep a copy
			// under its own key first: it can then be inspected and repaired
			configManager.setRSProfileConfiguration(RuneClickerConfig.GROUP, CORRUPT_BACKUP_KEY, stored);
			log.warn("Corrupt rune clicker state, starting fresh; the old save was copied to config key '{}': {}",
				CORRUPT_BACKUP_KEY, stored);
		}
		stateOwnerKey = loadedProfileKey;
	}

	/** One-time migration: old cookie counts become starting points. */
	private void migrateFromCookies()
	{
		String cookies = configManager.getRSProfileConfiguration(RuneClickerConfig.GROUP, LEGACY_COOKIE_KEY);
		if (cookies == null)
		{
			cookies = configManager.getConfiguration(RuneClickerConfig.GROUP, LEGACY_COOKIE_KEY);
		}
		Long startingPoints = cookies == null ? null : Longs.tryParse(cookies);
		game.reset(startingPoints == null ? 0 : startingPoints);
		saveState();
	}

	private void saveState()
	{
		// Never write one character's state onto another: if the active profile
		// changed since we loaded, skip the save and reload instead
		String currentKey = configManager.getRSProfileKey();
		if (!loggedIn || currentKey == null || !currentKey.equals(loadedProfileKey))
		{
			if (currentKey != null && !currentKey.equals(loadedProfileKey))
			{
				refresh();
			}
			return;
		}
		ticksSinceSave = 0;
		configManager.setRSProfileConfiguration(RuneClickerConfig.GROUP, STATE_KEY, game.serialize());
	}

	private static NewsLines loadNews()
	{
		try
		{
			return NewsLines.parse(Resources.readLines(
				Resources.getResource(RuneClickerConfig.class, "clicker_news.txt"), StandardCharsets.UTF_8));
		}
		catch (IOException | IllegalArgumentException e)
		{
			log.warn("Could not read the Runeclicker news", e);
			return NewsLines.parse(Collections.emptyList());
		}
	}

	// ---- Player actions (the rules themselves live in RuneClickerGame) ----

	/** Runs a purchase; saves and redraws if it went through. */
	private void act(BooleanSupplier purchase)
	{
		if (loggedIn && purchase.getAsBoolean())
		{
			saveState();
			refreshUi();
		}
	}

	private void onRuneClicked()
	{
		if (!loggedIn)
		{
			return;
		}
		RuneClickerGame.Click click = game.click(System.currentTimeMillis());
		if (click.crit)
		{
			stage.burst();
		}
		stage.floatText((click.crit ? "CRIT +" : "+") + format(click.gained),
			click.crit ? ColorScheme.BRAND_ORANGE : Color.WHITE, click.crit);
		stage.pulse();
		checkMilestones();
		refreshUi();
	}

	private void onGoldenClicked()
	{
		stage.hideGolden();
		scheduleNextGolden();
		if (!loggedIn)
		{
			return;
		}
		long now = System.currentTimeMillis();
		if (darkShowing)
		{
			RuneClickerGame.DarkCatch caught = game.catchDark(now);
			boolean drained = caught.outcome == DarkOutcome.DRAIN;
			stage.floatText(drained ? "Drained! x" + DRAIN_MULTIPLIER
				: caught.gained > 0 ? "+" + format(caught.gained)
				: "WRATH x" + WRATH_FRENZY_MULTIPLIER + "!", drained ? DIMMED : DARK, true);
			achievements.unlock(Achievement.DARK_GAMBLER);
		}
		else
		{
			double jackpot = game.catchGolden(now);
			stage.floatText(jackpot > 0 ? "+" + format(jackpot) : "FRENZY x" + FRENZY_MULTIPLIER + "!", Ui.GOLD, true);
		}
		stage.pulse();
		checkMilestones();
		saveState();
		refreshUi();
	}

	private void scheduleNextGolden()
	{
		nextGoldenAtMs = System.currentTimeMillis() + game.nextGoldenWaitSeconds() * 1000L;
	}

	private void onPrestige()
	{
		if (!loggedIn || !game.canPrestige() || JOptionPane.showConfirmDialog(this, prestigePreview(),
			"Are you sure?", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
		{
			return;
		}
		game.prestige();
		incomeHistory.markPrestige();
		stage.morphTo(RuneStage.tierColor(game.getTier()));
		runeButton.popIn();
		checkMilestones();
		saveState();
		refreshUi();
	}

	/** What the coming prestige (or ascension) does, for the confirm dialog. */
	private String prestigePreview()
	{
		if (game.isAscensionNext())
		{
			return "Ascend the Runespan?\n\nEVERYTHING resets and you go back to Air runes,"
				+ " but you gain 1 Runespan point to spend on permanent perks.\n"
				+ "All prestige costs grow x" + ASCENSION_COST_FACTOR + ": the first one will cost "
				+ format(game.prestigeCostAfterNext()) + ".";
		}
		int next = game.getTier() + 1;
		int unlock = upgradeUnlockingAt(next);
		List<String> kept = new ArrayList<>();
		if (game.getPerkCount(PERK_POUCH_KEEPER) > 0)
		{
			kept.add("pouches");
		}
		if (game.getPerkCount(PERK_GUILD_RECORDS) > 0)
		{
			kept.add("first two building upgrades");
		}
		return "Prestige to " + RUNE_NAMES[next] + " runes?\n\nPoints, buildings and upgrades reset"
			+ (kept.isEmpty() ? "" : " (kept: " + String.join(", ", kept) + ")") + ".\n"
			+ String.format("For good: buildings x%.2f -> x%.2f, clicks x%.2f -> x%.2f.\n",
				game.tierMultiplier(), game.tierMultiplier() * TIER_INCOME_BASE,
				game.clickTierMultiplier(), game.clickTierMultiplier() * CLICK_TIER_BASE)
			+ (unlock >= 0 ? "New in the shop: " + UPGRADE_NAMES[unlock] + ".\n" : "")
			+ (game.getPerkCount(PERK_HEAD_START) > 0
				? "Head start: you begin with " + HEAD_START_COUNT + " of each of the first five buildings.\n" : "")
			+ (next < MAX_TIER ? "Then " + RUNE_NAMES[next] + " -> " + RUNE_NAMES[next + 1] + " costs "
				: "Then ascending costs ") + format(game.prestigeCostAfterNext()) + ".";
	}

	/** Wipes this character's clicker progress after confirmation. */
	private void onResetProgress()
	{
		if (!loggedIn || JOptionPane.showConfirmDialog(this,
			"Reset ALL Runeclicker progress for this character?\n"
			+ "Points, tiers, upgrades, prestiges and ascensions will be wiped.\n"
			+ "This cannot be undone. (Achievements are kept.)",
			"Reset progress?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION)
		{
			return;
		}
		game.reset(0);
		stateOwnerKey = loadedProfileKey;
		scheduleNextGolden();
		saveState();
		refreshUi();
	}

	// ---- The 1 s game tick ----

	private void tick()
	{
		// Re-check every tick: logging out must stop the clock (no
		// offline/logged-out progress), and logging in must load the
		// character's state before any income accrues.
		if (!isPlaying())
		{
			if (loggedIn)
			{
				// Save the last few seconds while the profile key still
				// belongs to the character who earned them
				saveState();
				leaderboard.stopPublishing();
				loggedIn = false;
				stage.hideGolden();
				refreshUi();
			}
			return;
		}
		if (!loggedIn)
		{
			refresh();
			return;
		}

		long now = System.currentTimeMillis();
		updateAchievementBonus();
		game.tick(now);
		rateMeter.record(game.getLifetimePoints());
		incomeHistory.record(game.getLifetimePoints());

		if (stage.isGoldenShowing() && now > goldenVisibleUntilMs)
		{
			stage.hideGolden();
			scheduleNextGolden();
		}
		else if (!stage.isGoldenShowing() && now >= nextGoldenAtMs)
		{
			goldenVisibleUntilMs = now + GOLDEN_VISIBLE_S * 1000L;
			darkShowing = game.rollDarkRune();
			stage.showGolden(GOLDEN_VISIBLE_S * 1000L, darkShowing);
			if (!darkShowing)
			{
				game.goldenAppeared(); // dark runes don't count towards golden-rune achievements
			}
		}

		if (++ticksSinceNews >= NEWS_EVERY_TICKS)
		{
			nextHeadline();
		}
		checkMilestones();
		if (++ticksSinceSave >= AUTOSAVE_EVERY_TICKS)
		{
			saveState();
		}
		if (++ticksSinceShare >= SHARE_SCORE_EVERY_TICKS)
		{
			ticksSinceShare = 0;
			leaderboard.publish(game.getLifetimePoints(), game.getTier(), game.getAscensions());
		}
		refreshUi(1000);
	}

	private void nextHeadline()
	{
		ticksSinceNews = 0;
		headline = NEWS.pick(game.getTier(), random, headline);
		newsTicker.showHeadline(headline);
	}

	/** Each unlocked Runeclicker achievement adds 1% to all income. */
	private void updateAchievementBonus()
	{
		game.setAchievementBonusCount(Achievement.bonusCount(achievements.getUnlocked()));
	}

	private void checkMilestones()
	{
		// Don't evaluate while the game is loading — unlock announcements
		// would be dropped, and profile writes may not resolve
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		unlockIf(game.getLifetimePoints() >= 1e4, Achievement.POINTS_10K);
		unlockIf(game.getLifetimePoints() >= 1e6, Achievement.POINTS_1M);
		unlockIf(game.getLifetimePoints() >= 1e9, Achievement.POINTS_1B);
		unlockIf(game.getLifetimePoints() >= 1e12, Achievement.POINTS_1T);
		unlockIf(game.getTotalClicks() >= 1_000, Achievement.CLICKS_1K);
		unlockIf(game.getTotalPrestiges() >= 1, Achievement.FIRST_PRESTIGE);
		unlockIf(game.getTier() >= NATURE_TIER, Achievement.NATURE_TIER);
		unlockIf(game.getTier() >= MAX_TIER, Achievement.WRATH_TIER);
		unlockIf(game.getAscensions() >= 1, Achievement.FIRST_ASCENSION);
		unlockIf(game.getGoldenCaught() >= 10, Achievement.GOLDEN_10);
		unlockIf(game.getGoldenCaught() >= 50, Achievement.GOLDEN_50);
		unlockIf(game.getGoldenSeen() - game.getGoldenCaught() >= 10, Achievement.BUTTERFINGERS);
		unlockIf(game.getCritCount() >= 100, Achievement.CRIT_100);
		unlockIf(game.hasAllPouches(), Achievement.MAXED_POUCHES);
		unlockIf(IntStream.of(upgradeCounts()).anyMatch(count -> count >= 50), Achievement.BIG_SPENDER);
		unlockIf(game.getPerkCount(PERK_ATTUNEMENT) >= 3, Achievement.FULLY_ATTUNED);
	}

	private void unlockIf(boolean earned, Achievement achievement)
	{
		if (earned)
		{
			achievements.unlock(achievement);
		}
	}

	private int[] upgradeCounts()
	{
		return IntStream.range(0, UPGRADE_NAMES.length).map(game::getUpgradeCount).toArray();
	}

	// ---- Text ----

	/** Big numbers as the player chose in the config: every digit, or "1.234 billion". */
	private String format(double value)
	{
		return config.clickerShortNumbers() ? NumberText.formatShort(value) : NumberText.format(value);
	}

	/** Like {@link #format}, but small values keep a decimal ("0.5"). */
	private String formatRate(double value)
	{
		return value < 1_000 ? NumberText.formatRate(value) : format(value);
	}

	private static String twoDecimals(double value)
	{
		return String.format("%.2f", value);
	}

	/**
	 * HTML labels demand the width of their longest line, which would push the
	 * Buy buttons out of the narrow sidebar. A fixed width makes them wrap.
	 */
	private static String html(String inner)
	{
		return "<html><body style='width:76px'>" + inner + "</body></html>";
	}

	/**
	 * Sets a one-line label's text, shrinking its font (down to 9 pt) until it
	 * fits the sidebar. Its preferred width is capped too, so a number that
	 * still doesn't fit is cut short instead of widening the whole sidebar.
	 */
	private static void setFitted(JLabel label, String text, int maxSize)
	{
		Font font = label.getFont().deriveFont((float) maxSize);
		while (font.getSize() > 9 && label.getFontMetrics(font).stringWidth(text) > FIT_WIDTH)
		{
			font = font.deriveFont((float) font.getSize() - 1);
		}
		label.setFont(font);
		label.setText(text);
		int height = label.getFontMetrics(font).getHeight() + 2;
		label.setPreferredSize(new Dimension(Math.min(FIT_WIDTH, label.getFontMetrics(font).stringWidth(text) + 4), height));
		label.setMaximumSize(new Dimension(FIT_WIDTH, height));
	}

	/** What a synergy does, in one line. */
	private static String synergyEffect(int idx)
	{
		return idx == SYNERGY_CLICK
			? "Each click also earns " + (int) (SYNERGY_CLICK_SHARE * 100) + "% of one second of building income"
			: UPGRADE_NAMES[SYNERGY_TARGETS[idx]] + " +" + (int) SYNERGY_PERCENT_PER_SOURCE
				+ "% per " + UPGRADE_NAMES[SYNERGY_SOURCES[idx]] + " owned";
	}

	private static String boostText(String name, long endMs, long now)
	{
		return name + ": " + (endMs - now + 999) / 1000 + "s";
	}

	// ---- Drawing ----

	/** Redraws the rolling points total; the counter timer calls it while it rolls. */
	private void updatePointsLabel()
	{
		long now = System.currentTimeMillis();
		if (loggedIn)
		{
			setFitted(pointsLabel, format(shownPoints.value(now)) + " points", 15);
		}
		if (loggedIn && shownPoints.isRolling(now))
		{
			counterTimer.start();
		}
		else
		{
			counterTimer.stop();
		}
	}

	private void refreshUi()
	{
		refreshUi(200);
	}

	/** Redraws everything. Points gained since the last redraw roll in over {@code rollMs}. */
	private void refreshUi(int rollMs)
	{
		newsTicker.setVisible(config.clickerNews());
		runeButton.setState(loggedIn ? RUNE_NAMES[game.getTier()] : "Log in", loggedIn);
		stage.setActive(loggedIn);
		if (!loggedIn)
		{
			counterTimer.stop();
			setFitted(pointsLabel, "Log in to craft runes.", 15);
			setFitted(rateLabel, " ", 12);
			statusLabel.setText(" ");
			prestigeBar.setProgress(0, "", Color.GRAY);
			prestigeButton.setText("Prestige");
			prestigeButton.setEnabled(false);
			buildingStrip.setCounts(new int[0]);
			allShopRows.forEach(row -> row.button.setEnabled(false));
			statsLabel.setText(" ");
			return;
		}

		long now = System.currentTimeMillis();
		if (game.getPoints() != shownPoints.target())
		{
			shownPoints.rollTo(game.getPoints(), now, rollMs);
		}
		updatePointsLabel();
		buildingStrip.setCounts(upgradeCounts());
		refreshRune();
		refreshRates(now);
		refreshUpgrades(now);
		refreshPouches();
		refreshDaeyalt(now);
		refreshBuildingUpgrades(now);
		refreshSynergies();
		refreshPerks();
		refreshPrestige(now);
		incomeGraph.refresh(incomeHistory.size() > 0 ? "peak +" + formatRate(incomeHistory.peak()) + "/s" : "");
		statsLabel.setText(html("Lifetime: " + format(game.getLifetimePoints()) + " points, "
			+ format(game.getTotalClicks()) + " clicks<br>Prestiges: " + game.getTotalPrestiges()
			+ ", Ascensions: " + game.getAscensions()
			+ "<br>Golden runes caught: " + game.getGoldenCaught() + "/" + game.getGoldenSeen()
			+ "<br>Crits landed: " + format(game.getCritCount())
			+ "<br>Achievement bonus: +" + Math.round((game.achievementMultiplier() - 1) * 100) + "%"
			+ "<br><br>Tip: Shift-click a Buy button to buy up to " + BULK_BUY_COUNT
			+ ", Ctrl-click to buy as many as you can afford."));
	}

	private void refreshRune()
	{
		int tier = game.getTier();
		stage.setGlowColor(RuneStage.tierColor(tier));
		if (tier != runeIconTier)
		{
			runeIconTier = tier;
			whenLoaded(RUNE_ITEM_IDS[tier], img ->
			{
				runeButton.setSprite(img);
				stage.setRuneSprite(img);
			});
		}
	}

	/** The rate line, with its formula as a tooltip, and the active boosts counting down. */
	private void refreshRates(long now)
	{
		setFitted(rateLabel, "+" + format(game.pointsPerClick(now)) + "/click, +"
			+ format(game.pointsPerSecondExpected(now)) + "/s", 12);
		rateLabel.setToolTipText("<html>Click: (1 + talismans) x 2^pouches x " + CLICK_TIER_BASE + "^tier x boosts"
			+ " (" + (int) (CRIT_CHANCE * 100) + "% chance of x" + CRIT_MULTIPLIER + " crit)<br>"
			+ "Idle: sum of buildings (x2 per building upgrade, plus synergies)"
			+ " x " + TIER_INCOME_BASE + "^tier x boosts + auto-clicks<br>"
			+ "Achievements: x" + twoDecimals(game.achievementMultiplier())
			+ " (+" + (int) ACHIEVEMENT_BONUS_PERCENT + "% per Runeclicker achievement)<br>"
			+ "Rune tier: buildings x" + formatRate(game.tierMultiplier())
			+ ", clicks x" + twoDecimals(game.clickTierMultiplier()) + "<br>"
			+ boostsExplained(now) + "</html>");

		List<String> boosts = new ArrayList<>();
		if (game.isFrenzyActive(now))
		{
			boosts.add(boostText((game.getFrenzyMultiplier() == FRENZY_MULTIPLIER ? "Frenzy x" : "Wrath x")
				+ game.getFrenzyMultiplier(), game.getFrenzyEndMs(), now));
		}
		if (game.isDrainActive(now))
		{
			boosts.add(boostText("Drained x" + DRAIN_MULTIPLIER, game.getDrainEndMs(), now));
		}
		if (game.isDaeyaltActive(now))
		{
			boosts.add(boostText("Daeyalt x2", game.getDaeyaltBoostEndMs(), now));
		}
		statusLabel.setText(boosts.isEmpty() ? " " : String.join("  ·  ", boosts));
	}

	private String boostsExplained(long now)
	{
		return "boosts = 3^attunement x achievements (x2 Daeyalt, x" + FRENZY_MULTIPLIER
			+ " frenzy, x" + WRATH_FRENZY_MULTIPLIER + " wrath frenzy, x" + DRAIN_MULTIPLIER
			+ " drained while active) = " + twoDecimals(game.boostMultiplier(now));
	}

	private void refreshUpgrades(long now)
	{
		upgradeSection.set("Upgrades", 0, upgradeSection.foldHint());
		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			upgradeRows[i].panel.setVisible(game.isUpgradeUnlocked(i) && upgradeSection.expanded);
		}
		refreshTalisman(now);
		for (int i = 1; i < UPGRADE_NAMES.length; i++)
		{
			refreshBuilding(i, now);
		}
		int nextLocked = game.nextLockedUpgrade();
		lockedHintLabel.setVisible(nextLocked >= 0 && upgradeSection.expanded);
		if (nextLocked >= 0)
		{
			lockedHintLabel.setText(html("??? — unlocks at " + RUNE_NAMES[UPGRADE_UNLOCK_TIERS[nextLocked]] + " runes"));
		}
	}

	private void refreshTalisman(long now)
	{
		int owned = game.getUpgradeCount(0);
		int pouches = 1 << game.getPouchLevel();
		double boost = game.boostMultiplier(now);
		upgradeRows[0].setIcon(TALISMAN_ICON_IDS[game.getTier()]);
		upgradeRows[0].offer(RUNE_NAMES[game.getTier()] + " " + UPGRADE_NAMES[0] + " x" + owned
			+ " (+" + formatRate(pouches * game.clickTierMultiplier() * boost) + "/click)<br>", game.upgradeCost(0),
			"Points/click = (1 + talismans) x 2^pouches x " + CLICK_TIER_BASE + "^tier x boosts<br>"
			+ "= (1 + " + owned + ") x " + pouches + " x " + twoDecimals(game.clickTierMultiplier())
			+ " x " + formatRate(boost)
			+ (game.isSynergyOwned(SYNERGY_CLICK) ? " + " + SYNERGY_NAMES[SYNERGY_CLICK] : "")
			+ " = " + format(game.pointsPerClick(now)) + "<br>" + boostsExplained(now));
	}

	/** Shows what one more building yields right now, all multipliers included (ZMI at its average). */
	private void refreshBuilding(int i, long now)
	{
		int owned = game.getUpgradeCount(i);
		int upgrades = game.ownedBuildingUpgrades(i);
		double cost = game.upgradeCost(i);
		double multiplier = game.globalMultiplier(now);
		double synergies = game.synergyMultiplier(i);
		double each = UPGRADE_IDLE_RATES[i] * (1 << upgrades) * synergies * multiplier * averageYield(i);
		double idleIncome = game.pointsPerSecondExpected(now);
		upgradeRows[i].offer(UPGRADE_NAMES[i] + " x" + owned + " (+" + formatRate(each) + "/s)<br>", cost,
			"<b>" + UPGRADE_NAMES[i] + "</b><br>Each: +" + formatRate(each) + "/s"
			+ (owned > 0 ? ", all " + owned + ": +" + formatRate(each * owned) + "/s ("
				+ Math.round(100 * each * owned / idleIncome) + "% of idle income)" : "")
			+ "<br>Buying one pays for itself in ~" + NumberText.duration(cost / each)
			+ "<br>Base " + formatRate(UPGRADE_IDLE_RATES[i]) + "/s, x" + (1 << upgrades)
			+ " from " + upgrades + " of " + BUILDING_UPGRADES_PER_BUILDING + " building upgrades"
			+ (synergies > 1 ? ", x" + twoDecimals(synergies) + " from synergies" : "")
			+ ", x" + formatRate(multiplier) + " rune tier and boosts"
			+ (i != ZMI_INDEX ? "" : averageYield(i) == 1
				? "<br>Perfect Ourania: never fails."
				: "<br>10% of seconds yield nothing (it's ZMI)."));
	}

	private double averageYield(int building)
	{
		return building == ZMI_INDEX ? game.zmiYieldFactor() : 1;
	}

	private void refreshPouches()
	{
		int level = game.getPouchLevel();
		int multiplier = 1 << level;
		String tip = "Each pouch doubles points per click —<br>"
			+ "including what talismans add. Currently x" + multiplier
			+ " with " + level + " pouch(es).<br>Does not affect idle income."
			+ (game.getPerkCount(PERK_POUCH_KEEPER) > 0 ? "<br>Pouch keeper: kept on prestige." : "");
		// The icon is the next pouch to buy, or the last one when maxed
		pouchRow.setIcon(POUCH_ICON_IDS[Math.min(level, POUCH_ICON_IDS.length - 1)]);
		if (game.hasAllPouches())
		{
			pouchRow.set("All pouches owned<br>(x" + multiplier + "/click)", tip, false, true);
		}
		else
		{
			pouchRow.offer(POUCH_NAMES[level] + " (x2/click)<br>", game.nextPouchCost(), tip);
		}
	}

	private void refreshDaeyalt(long now)
	{
		String tip = "While active: ALL income x2 (clicks and idle)<br>for "
			+ DAEYALT_BOOST_SECONDS + " s, then " + DAEYALT_COOLDOWN_SECONDS / 60 + " min cooldown.";
		if (!game.isDaeyaltOwned())
		{
			daeyaltRow.button.setText("Buy");
			daeyaltRow.offer("Daeyalt shard infusion<br>(x2 for " + DAEYALT_BOOST_SECONDS + " s) ", DAEYALT_COST, tip);
		}
		else if (game.isDaeyaltActive(now))
		{
			daeyaltRow.button.setText("Active");
			daeyaltRow.set("Daeyalt boost ACTIVE: " + (game.getDaeyaltBoostEndMs() - now) / 1000 + " s", tip, false, true);
		}
		else if (now < game.getDaeyaltCooldownEndMs())
		{
			daeyaltRow.button.setText("Wait");
			daeyaltRow.set("Daeyalt recharging: " + (game.getDaeyaltCooldownEndMs() - now) / 1000 + " s", tip, false, false);
		}
		else
		{
			daeyaltRow.button.setText("Infuse");
			daeyaltRow.set("Daeyalt shard infusion ready", tip, true, true);
		}
	}

	private void refreshBuildingUpgrades(long now)
	{
		int toBuy = 0;
		for (int b = 1; b < UPGRADE_NAMES.length; b++)
		{
			for (int k = 0; k < BUILDING_UPGRADES_PER_BUILDING; k++)
			{
				boolean show = !game.isBuildingUpgradeOwned(b, k) && game.isBuildingUpgradeOffered(b, k);
				buildingUpgradeRows[b][k].panel.setVisible(show && buildingUpgradeSection.expanded);
				if (show)
				{
					toBuy++;
					buildingUpgradeRows[b][k].offer(BUILDING_UPGRADE_NAMES[b][k] + "<br>", buildingUpgradeCost(b, k),
						UPGRADE_NAMES[b] + " output x2:<br>+"
						+ formatRate(game.buildingRate(b) * game.globalMultiplier(now) * averageYield(b))
						+ "/s right now.<br>Offered once " + BUILDING_UPGRADE_COUNTS[k]
						+ " are owned. One-off; resets on prestige.");
				}
			}
		}
		int owned = game.ownedBuildingUpgradeCount();
		buildingUpgradeSection.header.setVisible(toBuy > 0 || owned > 0);
		buildingUpgradeSection.set("Building upgrades — " + owned + " owned", toBuy,
			"<html>Each doubles one building's output.<br>"
			+ "More appear at " + BUILDING_UPGRADE_COUNTS[1] + ", " + BUILDING_UPGRADE_COUNTS[2] + ", "
			+ BUILDING_UPGRADE_COUNTS[3] + " and " + BUILDING_UPGRADE_COUNTS[4] + " owned.</html>");
	}

	private void refreshSynergies()
	{
		StringBuilder active = new StringBuilder();
		int toBuy = 0;
		for (int i = 0; i < SYNERGY_NAMES.length; i++)
		{
			boolean owned = game.isSynergyOwned(i);
			boolean show = !owned && game.isSynergyOffered(i);
			synergyRows[i].panel.setVisible(show && synergySection.expanded);
			if (owned)
			{
				active.append("<br>").append(SYNERGY_NAMES[i]).append(": ").append(synergyEffect(i));
			}
			if (show)
			{
				toBuy++;
				synergyRows[i].offer(SYNERGY_NAMES[i] + "<br>", SYNERGY_COSTS[i],
					synergyEffect(i) + ".<br>One-off purchase; resets on prestige.");
			}
		}
		int owned = game.ownedSynergyCount();
		synergySection.header.setVisible(toBuy > 0 || owned > 0);
		synergySection.set("Synergies — " + owned + " of " + SYNERGY_NAMES.length + " active", toBuy, owned > 0
			? "<html>Active synergies:" + active + "</html>"
			: "<html>One-off purchases that make buildings boost each other.<br>"
			+ "More appear as you buy bigger buildings.</html>");
	}

	/** Runespan perks: teased before the first ascension, usable after. */
	private void refreshPerks()
	{
		boolean unlocked = game.getAscensions() > 0;
		int unspent = game.unspentRunespanPoints();
		if (unlocked)
		{
			perkSection.set("Runespan perks — " + unspent + " point(s)", 0, perkSection.foldHint());
		}
		else
		{
			perkSection.header.setText(html("??? — Ascend the Runespan to unlock"));
			perkSection.header.setToolTipText("<html>Reach Wrath runes and Ascend to earn Runespan points,<br>"
				+ "spent here on permanent perks.</html>");
		}
		for (int i = 0; i < PERK_NAMES.length; i++)
		{
			boolean maxed = game.isPerkMaxed(i);
			perkRows[i].panel.setVisible(unlocked && perkSection.expanded);
			perkRows[i].set(PERK_NAMES[i] + " x" + game.getPerkCount(i)
				+ (maxed ? " (owned)" : "<br>Cost: 1 Runespan point"),
				PERK_DESCRIPTIONS[i], unspent >= 1 && !maxed, maxed || unspent >= 1);
		}
	}

	/** The bar and button to the next prestige, with a rough time left from recent or idle income. */
	private void refreshPrestige(long now)
	{
		boolean ascend = game.isAscensionNext();
		double cost = game.prestigeCost();
		double fraction = game.getPoints() / cost;
		double perSecond = Math.max(rateMeter.perSecond(), game.pointsPerSecondExpected(now));
		String text = fraction >= 1 ? "Ready to " + (ascend ? "ascend!" : "prestige!")
			: (int) (fraction * 100) + "%" + (perSecond > 0
				? "  ·  ~" + NumberText.duration((cost - game.getPoints()) / perSecond) + " left" : "");
		prestigeBar.setProgress(fraction, text, ascend ? Ui.GOLD : RuneStage.tierColor(game.getTier() + 1));
		prestigeBar.setToolTipText("<html>" + format(game.getPoints()) + " of " + format(cost) + " points.<br>"
			+ "Time left is a guess from the last minute's income.</html>");

		prestigeButton.setText("<html><center>"
			+ (ascend ? "Ascend the Runespan" : "Prestige: " + RUNE_NAMES[game.getTier() + 1])
			+ "<br>" + format(cost) + "</center></html>");
		prestigeButton.setToolTipText("Cost: " + format(cost) + " points");
		prestigeButton.setEnabled(game.canPrestige());
	}
}
