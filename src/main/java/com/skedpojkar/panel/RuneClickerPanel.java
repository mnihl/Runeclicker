package com.skedpojkar.panel;

// Brings the game's constants (RUNE_NAMES, UPGRADE_NAMES, ...) into scope by bare name
import static com.skedpojkar.clicker.RuneClickerGame.*;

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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.GameState;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * Runecrafting clicker (replaces the old cookie clicker; existing cookie
 * counts migrate into starting points once, per character).
 *
 * Click the rune to craft (small crit chance); buy upgrades that craft for
 * you; catch golden runes when they appear; prestige through the real rune
 * tiers (Air → Wrath, each multiplying building income by 1.5 and clicks by
 * 1.25); after Wrath, Ascend for Runespan points spent on permanent perks.
 * Milestones print chat messages.
 * Idle income only accrues while the client is open and you're logged in.
 * All numbers are first-pass balance — tune freely (see RUNECLICKER_DESIGN.md).
 */
@Slf4j
public class RuneClickerPanel extends JPanel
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

	private static final int AUTOSAVE_EVERY_TICKS = 10;
	/** How often (in 1 s ticks) the score goes to the party leaderboard. */
	private static final int SHARE_SCORE_EVERY_TICKS = 30;
	/** How often (in 1 s ticks) the news ticker moves on to the next headline. */
	private static final int NEWS_EVERY_TICKS = 20;
	private static final String NEWS_RESOURCE = "/com/skedpojkar/clicker_news.txt";
	private static final NewsLines NEWS = loadNews();

	// Shop text colours: what you can afford now, what you can't, and the row dimmed
	private static final Color AFFORDABLE = new Color(110, 220, 120);
	private static final Color UNAFFORDABLE = new Color(235, 105, 95);
	private static final Color DIMMED = new Color(140, 140, 140);
	private static final Color GOLD = new Color(255, 205, 40);
	private static final Color DARK = new Color(215, 70, 120);
	/** How often the rolling points counter redraws, in ms. */
	private static final int COUNTER_FRAME_MS = 50;
	// The counters shrink their font to stay inside the sidebar as numbers grow
	private static final int POINTS_FONT_SIZE = 15;
	private static final int RATE_FONT_SIZE = 12;
	private static final int FIT_WIDTH = 198;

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
	private static final int SHOP_ICON_SIZE = 22;

	// The talisman row's icon follows the tier. Not every rune has a talisman
	// in OSRS (astral/blood/soul/wrath) — the elemental talisman stands in.
	private static final int[] TALISMAN_ICON_IDS = {
		ItemID.AIR_TALISMAN, ItemID.MIND_TALISMAN, ItemID.WATER_TALISMAN,
		ItemID.EARTH_TALISMAN, ItemID.FIRE_TALISMAN, ItemID.BODY_TALISMAN,
		ItemID.COSMIC_TALISMAN, ItemID.CHAOS_TALISMAN, ItemID.ELEMENTAL_TALISMAN,
		ItemID.NATURE_TALISMAN, ItemID.LAW_TALISMAN, ItemID.DEATH_TALISMAN,
		ItemID.ELEMENTAL_TALISMAN, ItemID.ELEMENTAL_TALISMAN, ItemID.ELEMENTAL_TALISMAN,
	};

	// The clickable rune is drawn larger than the native 36x32 item sprite
	private static final int RUNE_SIZE = 76;

	private final RuneClickerConfig config;
	private final ConfigManager configManager;
	private final Client client;
	private final ItemManager itemManager;
	private final AchievementManager achievements;
	private final PartyLeaderboard leaderboard;
	private final Random random = new Random();

	// The game itself (rules and saved state) lives in RuneClickerGame; this
	// panel only draws it, forwards clicks to it, and saves it.
	private final RuneClickerGame game = new RuneClickerGame(random);

	// Transient UI state
	private boolean loggedIn;
	private long nextGoldenAtMs;
	private long goldenVisibleUntilMs;
	private int ticksSinceSave;
	private int ticksSinceShare;
	private int ticksSinceNews;
	private String headline;
	private int glowTier = -1;
	private int runeIconTier = -1;
	// Points gained over the last minute, for the time-to-prestige estimate
	private final RateMeter rateMeter = new RateMeter(60);
	// Income over the last hour, for the graph
	private final IncomeHistory incomeHistory = new IncomeHistory();
	// The points shown roll smoothly towards the real total
	private final RollingCounter shownPoints = new RollingCounter();
	private final Timer counterTimer;
	private boolean refreshingFromTick;
	private boolean darkShowing;
	private Color normalText;

	// UI
	private final RuneButton runeButton;
	private final RuneStage stage;
	private final Timer tickTimer;
	private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
	private final JLabel pointsLabel = new JLabel("", SwingConstants.CENTER);
	private final JLabel rateLabel = new JLabel("", SwingConstants.CENTER);
	private final PrestigeBar prestigeBar = new PrestigeBar();
	private final NewsTicker newsTicker = new NewsTicker();
	private final BuildingStrip buildingStrip = new BuildingStrip(UPGRADE_NAMES);
	private final IncomeGraph incomeGraph = new IncomeGraph();
	// Shop: every row (for disabling them all when logged out) and the
	// foldable sections. The rows are filled in the constructor.
	private final List<ShopRow> allShopRows = new ArrayList<>();
	private final ShopRow[] upgradeRows = new ShopRow[UPGRADE_NAMES.length];
	private final ShopRow[] buildingUpgradeRows = new ShopRow[UPGRADE_NAMES.length * BUILDING_UPGRADES_PER_BUILDING];
	private final ShopRow[] synergyRows = new ShopRow[SYNERGY_NAMES.length];
	private final ShopRow[] perkRows = new ShopRow[PERK_NAMES.length];
	private ShopSection upgradeSection;
	private ShopSection buildingUpgradeSection;
	private ShopSection synergySection;
	private ShopSection perkSection;
	private ShopRow pouchRow;
	private ShopRow daeyaltRow;
	private final JLabel lockedHintLabel = new JLabel();
	private int talismanIconTier = -1;
	private int pouchIconLevel = -1;
	private final JButton prestigeButton = new JButton();
	private final JLabel statsLabel = new JLabel();

	public RuneClickerPanel(RuneClickerConfig config, ConfigManager configManager, Client client,
		ItemManager itemManager, AchievementManager achievements,
		PartyLeaderboard leaderboard)
	{
		this.config = config;
		this.configManager = configManager;
		this.client = client;
		this.itemManager = itemManager;
		this.achievements = achievements;
		this.leaderboard = leaderboard;
		runeButton = new RuneButton(RUNE_SIZE, this::onRuneClicked);
		stage = new RuneStage(runeButton, random, this::onGoldenClicked);
		counterTimer = new Timer(COUNTER_FRAME_MS, e -> updatePointsLabel());

		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		// Top: the rune on its stage (glow, floating numbers, golden runes),
		// counters, and the way to the next prestige
		pointsLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
		rateLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
		statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
		statusLabel.setForeground(GOLD);
		normalText = pointsLabel.getForeground();

		JPanel top = new JPanel();
		top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
		top.setOpaque(false);
		for (javax.swing.JComponent c : new javax.swing.JComponent[]{stage, statusLabel, pointsLabel, rateLabel, prestigeBar, prestigeButton})
		{
			c.setAlignmentX(Component.CENTER_ALIGNMENT);
		}
		top.add(stage);
		top.add(statusLabel);
		top.add(pointsLabel);
		top.add(rateLabel);
		top.add(Box.createVerticalStrut(6));
		top.add(prestigeBar);
		top.add(Box.createVerticalStrut(4));
		top.add(prestigeButton);
		prestigeButton.addActionListener(e -> onPrestige());
		// Cap widths: the fixed ~225px sidebar must never be widened (that
		// resizes the client window). The prestige button is two lines tall so
		// even huge full-digit costs stay legible.
		prestigeButton.setPreferredSize(new Dimension(200, 42));
		prestigeButton.setMaximumSize(new Dimension(200, 42));

		// Middle: the shop
		JPanel shop = new JPanel();
		shop.setLayout(new BoxLayout(shop, BoxLayout.Y_AXIS));
		shop.setOpaque(false);
		// The buildings you own, as a row of icons with counts
		buildingStrip.setAlignmentX(Component.LEFT_ALIGNMENT);
		for (int i = 1; i < UPGRADE_NAMES.length; i++)
		{
			AsyncBufferedImage icon = itemManager.getImage(UPGRADE_ICON_IDS[i]);
			buildingStrip.setIcon(i, icon);
			icon.onLoaded(buildingStrip::repaint);
		}
		shop.add(buildingStrip);
		shop.add(Box.createVerticalStrut(4));
		upgradeSection = new ShopSection(shop, 0);
		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			final int idx = i;
			upgradeRows[i] = new ShopRow(shop, UPGRADE_ICON_IDS[i], e -> buyUpgrade(idx,
				(e.getModifiers() & java.awt.event.ActionEvent.SHIFT_MASK) != 0,
				(e.getModifiers() & java.awt.event.ActionEvent.CTRL_MASK) != 0));
			upgradeRows[i].button.setToolTipText("<html>Shift-click: buy up to " + BULK_BUY_COUNT
				+ "<br>Ctrl-click: buy as many as you can afford</html>");
		}
		// Teaser for the next building the current rune tier doesn't sell yet
		lockedHintLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
		lockedHintLabel.setForeground(java.awt.Color.GRAY);
		lockedHintLabel.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 0));
		lockedHintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		shop.add(lockedHintLabel);
		pouchRow = new ShopRow(shop, POUCH_ICON_IDS[0], e -> buyPouch());
		daeyaltRow = new ShopRow(shop, ItemID.DAEYALT_SHARD, e -> onDaeyaltButton());

		// Building upgrades and synergies are one-off purchases: a row only shows
		// while it can be bought, and owned ones are counted in the header
		buildingUpgradeSection = new ShopSection(shop, 8);
		for (int b = 1; b < UPGRADE_NAMES.length; b++)
		{
			for (int k = 0; k < BUILDING_UPGRADES_PER_BUILDING; k++)
			{
				final int building = b;
				final int upgrade = k;
				buildingUpgradeRows[b * BUILDING_UPGRADES_PER_BUILDING + k] = new ShopRow(shop,
					UPGRADE_ICON_IDS[b], e -> buyBuildingUpgrade(building, upgrade));
			}
		}
		synergySection = new ShopSection(shop, 8);
		for (int i = 0; i < SYNERGY_NAMES.length; i++)
		{
			final int idx = i;
			int iconId = i == SYNERGY_CLICK ? ItemID.AIR_TALISMAN : UPGRADE_ICON_IDS[SYNERGY_TARGETS[i]];
			synergyRows[i] = new ShopRow(shop, iconId, e -> buySynergy(idx));
		}

		// Runespan perks (hidden until the first ascension)
		perkSection = new ShopSection(shop, 8);
		for (int i = 0; i < PERK_NAMES.length; i++)
		{
			final int idx = i;
			perkRows[i] = new ShopRow(shop, PERK_ICON_IDS[i], e -> buyPerk(idx));
		}

		// Stats at the bottom of the shop, under a graph of the last hour's income
		incomeGraph.setAlignmentX(Component.LEFT_ALIGNMENT);
		JPanel graphWrap = new JPanel(new BorderLayout());
		graphWrap.setOpaque(false);
		graphWrap.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
		graphWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
		graphWrap.setMaximumSize(new Dimension(190, 70));
		graphWrap.add(incomeGraph, BorderLayout.CENTER);
		shop.add(graphWrap);
		statsLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
		statsLabel.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
		statsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		shop.add(statsLabel);

		JButton helpButton = new JButton("Help");
		helpButton.addActionListener(e -> JOptionPane.showMessageDialog(this,
			"Click the rune to earn points. Buy talismans for stronger clicks\n"
			+ "and buildings for steady income while logged in.\n\n"
			+ "Shift-click Buy for up to " + BULK_BUY_COUNT + " at once. Ctrl-click to buy the maximum.\n"
			+ "Catch golden runes for rewards. Dark runes can help or hurt.\n\n"
			+ "Prestige to advance from Air to Wrath, then ascend for permanent perks.\n"
			+ "Your progress saves automatically for each character.",
			"How to play Runeclicker", JOptionPane.INFORMATION_MESSAGE));

		// Destructive reset at the very bottom, out of the way
		JButton resetButton = new JButton("Reset progress");
		resetButton.setAlignmentX(Component.LEFT_ALIGNMENT);
		resetButton.setToolTipText("Wipe this character's Runeclicker progress (achievements kept)");
		resetButton.addActionListener(e -> onResetProgress());
		JPanel resetWrap = new JPanel(new BorderLayout());
		resetWrap.setOpaque(false);
		resetWrap.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
		resetWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		resetWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
		resetWrap.add(helpButton, BorderLayout.WEST);
		resetWrap.add(resetButton, BorderLayout.EAST);
		shop.add(resetWrap);

		JScrollPane scroll = new JScrollPane(shop,
			JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());

		add(top, BorderLayout.NORTH);
		add(scroll, BorderLayout.CENTER);
		add(newsTicker, BorderLayout.SOUTH);

		scheduleNextGolden();
		refresh();

		// 1 s game tick: idle income, timers, UI refresh, throttled saves.
		// Swing timers only fire while the client runs = no offline progress.
		tickTimer = new Timer(1000, e -> tick());
		tickTimer.start();
	}

	/**
	 * Saves and stops the 1 s tick. Called when the plugin shuts down: without
	 * it the timer kept running after the plugin was turned off, and turning it
	 * back on left two panels saving over each other.
	 */
	public void shutDown()
	{
		tickTimer.stop();
		counterTimer.stop();
		runeButton.stop();
		stage.stop();
		newsTicker.stop();
		saveState();
	}

	/** A foldable shop section's header: click it to show or hide its rows. */
	private final class ShopSection
	{
		final JLabel header = new JLabel();
		boolean expanded = true;

		ShopSection(JPanel shop, int topGap)
		{
			header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
			header.setBorder(BorderFactory.createEmptyBorder(topGap, 0, 2, 0));
			header.setAlignmentX(Component.LEFT_ALIGNMENT);
			header.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
			header.addMouseListener(new java.awt.event.MouseAdapter()
			{
				@Override
				public void mouseClicked(java.awt.event.MouseEvent e)
				{
					expanded = !expanded;
					refreshUi();
				}
			});
			shop.add(header);
		}

		/** "▼ title", plus how many rows are waiting while it's folded. */
		void setTitle(String title, int toBuy)
		{
			header.setText(html((expanded ? "▼ " : "▶ ") + title
				+ (!expanded && toBuy > 0 ? " (" + toBuy + " to buy)" : "")));
		}
	}

	/** One shop row: an item icon, a two-line description and a Buy button. */
	private final class ShopRow
	{
		final JLabel icon = new JLabel();
		final JLabel label = new JLabel();
		final JButton button = new JButton("Buy");
		final JPanel panel = new JPanel(new BorderLayout(4, 0));

		ShopRow(JPanel shop, int iconItemId, java.awt.event.ActionListener onBuy)
		{
			icon.setPreferredSize(new Dimension(SHOP_ICON_SIZE + 2, SHOP_ICON_SIZE + 2));
			setItemIcon(icon, iconItemId);
			label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
			button.setMargin(new Insets(2, 6, 2, 6));
			button.addActionListener(onBuy);
			panel.setOpaque(false);
			panel.setAlignmentX(Component.LEFT_ALIGNMENT);
			panel.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
			panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
			panel.add(icon, BorderLayout.WEST);
			panel.add(label, BorderLayout.CENTER);
			panel.add(button, BorderLayout.EAST);
			shop.add(panel);
			allShopRows.add(this);
		}

		/** Fills the row; its text is dimmed unless {@code bright}. */
		void set(String text, String tooltip, boolean buyable, boolean bright)
		{
			label.setText(html(text));
			label.setToolTipText(tooltip);
			button.setEnabled(buyable);
			label.setForeground(bright ? normalText : DIMMED);
		}
	}

	private void setItemIcon(JLabel target, int itemId)
	{
		AsyncBufferedImage img = itemManager.getImage(itemId);
		Runnable apply = () ->
		{
			target.setIcon(new ImageIcon(img.getScaledInstance(
				SHOP_ICON_SIZE, SHOP_ICON_SIZE, java.awt.Image.SCALE_SMOOTH)));
			target.repaint();
		};
		apply.run();
		img.onLoaded(apply);
	}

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
		net.runelite.api.GameState gs = client.getGameState();
		return (gs == GameState.LOGGED_IN || gs == GameState.LOADING)
			&& configManager.getRSProfileKey() != null;
	}

	/** Reloads state for the current character. Called on login/account switch. */
	public void refresh()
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

	// ---- Player actions (the rules themselves live in RuneClickerGame) ----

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
			stage.floatText("CRIT +" + format(click.gained), ColorScheme.BRAND_ORANGE, true);
		}
		else
		{
			stage.floatText("+" + format(click.gained), Color.WHITE, false);
		}
		stage.pulse();
		checkMilestones();
		refreshUi();
	}

	private void onGoldenClicked()
	{
		stage.hideGolden();
		goldenVisibleUntilMs = 0;
		scheduleNextGolden();
		if (!loggedIn)
		{
			return;
		}

		long now = System.currentTimeMillis();
		if (darkShowing)
		{
			RuneClickerGame.DarkCatch caught = game.catchDark(now);
			switch (caught.outcome)
			{
				case JACKPOT:
					stage.floatText("+" + format(caught.gained), DARK, true);
					break;
				case WRATH_FRENZY:
					stage.floatText("WRATH x" + WRATH_FRENZY_MULTIPLIER + "!", DARK, true);
					break;
				default:
					stage.floatText("Drained! x" + DRAIN_MULTIPLIER, DIMMED, true);
					break;
			}
			achievements.unlock(Achievement.DARK_GAMBLER);
		}
		else
		{
			double jackpot = game.catchGolden(now);
			stage.floatText(jackpot > 0 ? "+" + format(jackpot) : "FRENZY x" + FRENZY_MULTIPLIER + "!", GOLD, true);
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

	private void buyUpgrade(int idx, boolean bulk, boolean max)
	{
		if (!loggedIn)
		{
			return;
		}
		int bought = max ? game.buyMaxUpgrade(idx) : game.buyUpgrade(idx, bulk);
		if (bought > 0)
		{
			saveState();
			refreshUi();
		}
	}

	private void buyBuildingUpgrade(int building, int k)
	{
		if (loggedIn && game.buyBuildingUpgrade(building, k))
		{
			saveState();
			refreshUi();
		}
	}

	private void buyPouch()
	{
		if (loggedIn && game.buyPouch())
		{
			saveState();
			refreshUi();
		}
	}

	private void buySynergy(int idx)
	{
		if (loggedIn && game.buySynergy(idx))
		{
			saveState();
			refreshUi();
		}
	}

	/** What a synergy does, in one line. */
	private static String synergyEffect(int idx)
	{
		if (idx == SYNERGY_CLICK)
		{
			return "Each click also earns " + (int) (SYNERGY_CLICK_SHARE * 100) + "% of one second of building income";
		}
		return UPGRADE_NAMES[SYNERGY_TARGETS[idx]] + " +" + (int) SYNERGY_PERCENT_PER_SOURCE
			+ "% per " + UPGRADE_NAMES[SYNERGY_SOURCES[idx]] + " owned";
	}

	private void buyPerk(int idx)
	{
		if (loggedIn && game.buyPerk(idx))
		{
			saveState();
			refreshUi();
		}
	}

	/** One button, two jobs: buys the infusion, then activates it once owned. */
	private void onDaeyaltButton()
	{
		if (!loggedIn)
		{
			return;
		}
		if (!game.isDaeyaltOwned())
		{
			if (!game.buyDaeyalt())
			{
				return;
			}
			saveState();
		}
		else
		{
			game.activateDaeyalt(System.currentTimeMillis());
		}
		refreshUi();
	}

	private void onPrestige()
	{
		if (!loggedIn || !game.canPrestige())
		{
			return;
		}

		if (JOptionPane.showConfirmDialog(this, prestigePreview(), "Are you sure?",
			JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
		{
			return;
		}

		game.prestige();
		incomeHistory.markPrestige();
		// The new rune arrives with a flash and its own glow
		glowTier = game.getTier();
		stage.morphTo(RuneStage.TIER_COLORS[glowTier]);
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
		List<String> kept = new ArrayList<>();
		if (game.getPerkCount(PERK_POUCH_KEEPER) > 0)
		{
			kept.add("pouches");
		}
		if (game.getPerkCount(PERK_GUILD_RECORDS) > 0)
		{
			kept.add("first two building upgrades");
		}
		StringBuilder sb = new StringBuilder("Prestige to ").append(RUNE_NAMES[next]).append(" runes?\n\n")
			.append("Points, buildings and upgrades reset")
			.append(kept.isEmpty() ? "" : " (kept: " + String.join(", ", kept) + ")").append(".\n")
			.append(String.format("For good: buildings x%.2f -> x%.2f, clicks x%.2f -> x%.2f.\n",
				Math.pow(TIER_INCOME_BASE, next - 1), Math.pow(TIER_INCOME_BASE, next),
				Math.pow(CLICK_TIER_BASE, next - 1), Math.pow(CLICK_TIER_BASE, next)));
		int unlock = upgradeUnlockingAt(next);
		if (unlock >= 0)
		{
			sb.append("New in the shop: ").append(UPGRADE_NAMES[unlock]).append(".\n");
		}
		if (game.getPerkCount(PERK_HEAD_START) > 0)
		{
			sb.append("Head start: you begin with ").append(HEAD_START_COUNT)
				.append(" of each of the first five buildings.\n");
		}
		sb.append(next < MAX_TIER
			? "Then " + RUNE_NAMES[next] + " -> " + RUNE_NAMES[next + 1] + " costs "
			: "Then ascending costs ").append(format(game.prestigeCostAfterNext())).append(".");
		return sb.toString();
	}

	/** Each unlocked Runeclicker achievement adds 1% to all income. */
	private void updateAchievementBonus()
	{
		game.setAchievementBonusCount(Achievement.bonusCount(achievements.getUnlocked()));
	}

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
				counterTimer.stop();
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

		// Golden rune appearance/expiry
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
		// On the first tick after logging in, then every 30 s
		if (++ticksSinceShare >= SHARE_SCORE_EVERY_TICKS)
		{
			ticksSinceShare = 0;
			leaderboard.publish(game.getLifetimePoints(), game.getTier(), game.getAscensions());
		}
		refreshingFromTick = true;
		refreshUi();
		refreshingFromTick = false;
	}

	// ---- Achievements (chat announcements handled by AchievementManager) ----

	private void checkMilestones()
	{
		// Don't evaluate while the game is loading — unlock announcements
		// would be dropped, and profile writes may not resolve
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		double lifetimePoints = game.getLifetimePoints();
		if (lifetimePoints >= 10_000)
		{
			achievements.unlock(Achievement.POINTS_10K);
		}
		if (lifetimePoints >= 1_000_000)
		{
			achievements.unlock(Achievement.POINTS_1M);
		}
		if (lifetimePoints >= 1_000_000_000)
		{
			achievements.unlock(Achievement.POINTS_1B);
		}
		if (lifetimePoints >= 1_000_000_000_000L)
		{
			achievements.unlock(Achievement.POINTS_1T);
		}
		if (game.getTotalClicks() >= 1_000)
		{
			achievements.unlock(Achievement.CLICKS_1K);
		}
		if (game.getTotalPrestiges() >= 1)
		{
			achievements.unlock(Achievement.FIRST_PRESTIGE);
		}
		if (game.getTier() >= NATURE_TIER)
		{
			achievements.unlock(Achievement.NATURE_TIER);
		}
		if (game.getTier() >= MAX_TIER)
		{
			achievements.unlock(Achievement.WRATH_TIER);
		}
		if (game.getAscensions() >= 1)
		{
			achievements.unlock(Achievement.FIRST_ASCENSION);
		}
		if (game.getGoldenCaught() >= 10)
		{
			achievements.unlock(Achievement.GOLDEN_10);
		}
		if (game.getGoldenCaught() >= 50)
		{
			achievements.unlock(Achievement.GOLDEN_50);
		}
		if (game.getGoldenSeen() - game.getGoldenCaught() >= 10)
		{
			achievements.unlock(Achievement.BUTTERFINGERS);
		}
		if (game.getCritCount() >= 100)
		{
			achievements.unlock(Achievement.CRIT_100);
		}
		if (game.hasAllPouches())
		{
			achievements.unlock(Achievement.MAXED_POUCHES);
		}
		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			if (game.getUpgradeCount(i) >= 50)
			{
				achievements.unlock(Achievement.BIG_SPENDER);
				break;
			}
		}
		if (game.getPerkCount(PERK_ATTUNEMENT) >= 3)
		{
			achievements.unlock(Achievement.FULLY_ATTUNED);
		}
	}

	// ---- Persistence (the save format itself lives in RuneClickerGame) ----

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
		double startingPoints;
		try
		{
			startingPoints = cookies == null ? 0 : Long.parseLong(cookies);
		}
		catch (NumberFormatException e)
		{
			startingPoints = 0;
		}
		game.resetWithStartingPoints(startingPoints);
		saveState();
	}

	/** Wipes this character's clicker progress after confirmation. */
	private void onResetProgress()
	{
		if (!loggedIn)
		{
			return;
		}
		int confirm = JOptionPane.showConfirmDialog(this,
			"Reset ALL Runeclicker progress for this character?\n"
			+ "Points, tiers, upgrades, prestiges and ascensions will be wiped.\n"
			+ "This cannot be undone. (Achievements are kept.)",
			"Reset progress?", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
		if (confirm != JOptionPane.YES_OPTION)
		{
			return;
		}
		game.reset();
		stateOwnerKey = loadedProfileKey;
		scheduleNextGolden();
		saveState();
		refreshUi();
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

	// ---- UI ----

	/** Redraws the rolling points total; the counter timer calls it while it rolls. */
	private void updatePointsLabel()
	{
		if (!loggedIn)
		{
			counterTimer.stop();
			return;
		}
		long now = System.currentTimeMillis();
		setFitted(pointsLabel, format(shownPoints.value(now)) + " points", POINTS_FONT_SIZE);
		if (!shownPoints.isRolling(now))
		{
			counterTimer.stop();
		}
		else if (!counterTimer.isRunning())
		{
			counterTimer.start();
		}
	}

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
		Dimension size = new Dimension(Math.min(FIT_WIDTH, label.getFontMetrics(font).stringWidth(text) + 4),
			label.getFontMetrics(font).getHeight() + 2);
		label.setPreferredSize(size);
		label.setMaximumSize(new Dimension(FIT_WIDTH, size.height));
	}

	/** "Cost: N" in green when affordable, red when not. */
	private String costText(double cost, double points)
	{
		return "<font color='" + hex(points >= cost ? AFFORDABLE : UNAFFORDABLE) + "'>Cost: " + format(cost) + "</font>";
	}

	private static String hex(Color c)
	{
		return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
	}

	private void nextHeadline()
	{
		ticksSinceNews = 0;
		headline = NEWS.pick(game.getTier(), random, headline);
		newsTicker.showHeadline(headline);
	}

	private static NewsLines loadNews()
	{
		try (InputStream in = RuneClickerPanel.class.getResourceAsStream(NEWS_RESOURCE))
		{
			if (in != null)
			{
				BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
				return NewsLines.parse(reader.lines().collect(Collectors.toList()));
			}
		}
		catch (IOException e)
		{
			log.warn("Could not read the Runeclicker news", e);
		}
		return NewsLines.parse(Collections.emptyList());
	}

	private String upgradeDisplayName(int i)
	{
		// The talisman is flavored after the current rune tier
		return i == 0 ? RUNE_NAMES[game.getTier()] + " " + UPGRADE_NAMES[0] : UPGRADE_NAMES[i];
	}

	private void refreshUi()
	{
		newsTicker.setVisible(config.clickerNews());
		if (!loggedIn)
		{
			runeButton.setState("Log in", false);
			stage.setActive(false);
			setFitted(pointsLabel, "Log in to craft runes.", POINTS_FONT_SIZE);
			setFitted(rateLabel, " ", RATE_FONT_SIZE);
			statusLabel.setText(" ");
			prestigeBar.setProgress(0, "", Color.GRAY);
			prestigeButton.setText("Prestige");
			prestigeButton.setEnabled(false);
			buildingStrip.setCounts(new int[UPGRADE_NAMES.length]);
			for (ShopRow row : allShopRows)
			{
				row.button.setEnabled(false);
			}
			statsLabel.setText(" ");
			return;
		}

		// A snapshot of the game for this redraw
		long now = System.currentTimeMillis();
		int tier = game.getTier();
		double points = game.getPoints();
		int pouchLevel = game.getPouchLevel();
		int pouchMultiplier = (int) Math.pow(2, pouchLevel);
		double gm = game.globalMultiplier(now);
		double boost = game.boostMultiplier(now);
		double idleIncome = game.pointsPerSecondExpected(now);

		runeButton.setState(RUNE_NAMES[tier], true);
		stage.setActive(true);
		if (tier != glowTier)
		{
			glowTier = tier;
			stage.setGlowColor(RuneStage.TIER_COLORS[tier]);
		}
		setRuneIcon();
		// Gains roll in: over the second until the next tick for idle income,
		// quickly for clicks and golden runes. Spending shows at once.
		if (points != shownPoints.target())
		{
			shownPoints.rollTo(points, now, refreshingFromTick ? 1000 : 200);
		}
		updatePointsLabel();
		setFitted(rateLabel, "+" + format(game.pointsPerClick(now)) + "/click, +" + format(idleIncome) + "/s", RATE_FONT_SIZE);

		String boostsExplained = "boosts = 3^attunement x achievements (x2 Daeyalt, x" + FRENZY_MULTIPLIER
			+ " frenzy, x" + WRATH_FRENZY_MULTIPLIER + " wrath frenzy, x" + DRAIN_MULTIPLIER
			+ " drained while active) = " + String.format("%.2f", boost);
		rateLabel.setToolTipText("<html>Click: (1 + talismans) x 2^pouches x " + CLICK_TIER_BASE + "^tier x boosts"
			+ " (" + (int) (CRIT_CHANCE * 100) + "% chance of x" + CRIT_MULTIPLIER + " crit)<br>"
			+ "Idle: sum of buildings (x2 per building upgrade, plus synergies)"
			+ " x " + TIER_INCOME_BASE + "^tier x boosts + auto-clicks<br>"
			+ "Achievements: x" + String.format("%.2f", game.achievementMultiplier())
			+ " (+" + (int) ACHIEVEMENT_BONUS_PERCENT + "% per Runeclicker achievement)<br>"
			+ "Rune tier: buildings x" + formatRate(game.tierMultiplier())
			+ ", clicks x" + String.format("%.2f", game.clickTierMultiplier()) + "<br>"
			+ boostsExplained + "</html>");

		// Active boosts, counting down
		List<String> boosts = new ArrayList<>();
		if (game.isFrenzyActive(now))
		{
			boosts.add((game.getFrenzyMultiplier() == FRENZY_MULTIPLIER ? "Frenzy x" : "Wrath x")
				+ game.getFrenzyMultiplier() + ": " + (game.getFrenzyEndMs() - now + 999) / 1000 + "s");
		}
		if (game.isDrainActive(now))
		{
			boosts.add("Drained x" + DRAIN_MULTIPLIER + ": " + (game.getDrainEndMs() - now + 999) / 1000 + "s");
		}
		if (game.isDaeyaltActive(now))
		{
			boosts.add("Daeyalt x2: " + (game.getDaeyaltBoostEndMs() - now + 999) / 1000 + "s");
		}
		statusLabel.setText(boosts.isEmpty() ? " " : String.join("  ·  ", boosts));

		// The village: every building you own, with counts
		int[] counts = new int[UPGRADE_NAMES.length];
		for (int i = 1; i < counts.length; i++)
		{
			counts[i] = game.getUpgradeCount(i);
		}
		buildingStrip.setCounts(counts);

		for (int i = 0; i < UPGRADE_NAMES.length; i++)
		{
			// Show what buying one actually yields right now, ALL multipliers
			// included. ZMI shows its expected yield to agree with the top rate
			// line. Buildings above the current rune tier aren't sold yet.
			boolean unlocked = game.isUpgradeUnlocked(i);
			upgradeRows[i].panel.setVisible(unlocked && upgradeSection.expanded);
			if (!unlocked)
			{
				continue;
			}

			int owned = game.getUpgradeCount(i);
			double cost = game.upgradeCost(i);
			boolean affordable = points >= cost;
			if (i == 0)
			{
				double perTalisman = pouchMultiplier * game.clickTierMultiplier() * boost;
				upgradeRows[i].set(upgradeDisplayName(i) + " x" + owned
					+ " (+" + formatRate(perTalisman) + "/click)<br>" + costText(cost, points),
					"<html>Points/click = (1 + talismans) x 2^pouches x "
					+ CLICK_TIER_BASE + "^tier x boosts<br>"
					+ "= (1 + " + owned + ") x " + pouchMultiplier + " x " + String.format("%.2f", game.clickTierMultiplier())
					+ " x " + formatRate(boost)
					+ (game.isSynergyOwned(SYNERGY_CLICK) ? " + " + SYNERGY_NAMES[SYNERGY_CLICK] : "")
					+ " = " + format(game.pointsPerClick(now)) + "<br>" + boostsExplained + "</html>",
					affordable, affordable);
				continue;
			}

			int upgrades = game.ownedBuildingUpgrades(i);
			double synergyMult = game.synergyMultiplier(i);
			double zmi = i == ZMI_INDEX ? game.zmiYieldFactor() : 1;
			double each = UPGRADE_IDLE_RATES[i] * Math.pow(2, upgrades) * synergyMult * gm * zmi;
			double all = each * owned;
			StringBuilder tip = new StringBuilder("<html><b>").append(UPGRADE_NAMES[i]).append("</b><br>")
				.append("Each: +").append(formatRate(each)).append("/s");
			if (owned > 0)
			{
				tip.append(", all ").append(owned).append(": +").append(formatRate(all)).append("/s (")
					.append(Math.round(idleIncome > 0 ? 100 * all / idleIncome : 0)).append("% of idle income)");
			}
			tip.append("<br>Buying one pays for itself in ~").append(NumberText.duration(cost / each))
				.append("<br>Base ").append(formatRate(UPGRADE_IDLE_RATES[i])).append("/s, x").append(1 << upgrades)
				.append(" from ").append(upgrades).append(" of ").append(BUILDING_UPGRADES_PER_BUILDING)
				.append(" building upgrades");
			if (synergyMult > 1)
			{
				tip.append(", x").append(String.format("%.2f", synergyMult)).append(" from synergies");
			}
			tip.append(", x").append(formatRate(gm)).append(" rune tier and boosts");
			if (i == ZMI_INDEX)
			{
				tip.append(game.getPerkCount(PERK_PERFECT_ZMI) > 0
					? "<br>Perfect Ourania: never fails."
					: "<br>10% of seconds yield nothing (it's ZMI).");
			}
			upgradeRows[i].set(upgradeDisplayName(i) + " x" + owned + " (+" + formatRate(each) + "/s)<br>"
				+ costText(cost, points), tip.append("</html>").toString(), affordable, affordable);
		}

		upgradeSection.setTitle("Upgrades", 0);
		upgradeSection.header.setToolTipText(upgradeSection.expanded ? "Click to collapse" : "Click to expand");

		int nextLocked = game.nextLockedUpgrade();
		lockedHintLabel.setVisible(nextLocked >= 0 && upgradeSection.expanded);
		if (nextLocked >= 0)
		{
			lockedHintLabel.setText(html("??? — unlocks at " + RUNE_NAMES[UPGRADE_UNLOCK_TIERS[nextLocked]] + " runes"));
		}

		// The talisman icon follows the current tier
		if (tier != talismanIconTier)
		{
			talismanIconTier = tier;
			setItemIcon(upgradeRows[0].icon, TALISMAN_ICON_IDS[tier]);
		}

		// The pouch icon shows the next pouch to buy (or the last one when maxed)
		int pouchIconIdx = Math.min(pouchLevel, POUCH_ICON_IDS.length - 1);
		if (pouchIconIdx != pouchIconLevel)
		{
			pouchIconLevel = pouchIconIdx;
			setItemIcon(pouchRow.icon, POUCH_ICON_IDS[pouchIconIdx]);
		}

		String pouchTip = "<html>Each pouch doubles points per click —<br>"
			+ "including what talismans add. Currently x" + pouchMultiplier
			+ " with " + pouchLevel + " pouch(es).<br>Does not affect idle income."
			+ (game.getPerkCount(PERK_POUCH_KEEPER) > 0 ? "<br>Pouch keeper: kept on prestige." : "") + "</html>";
		if (game.hasAllPouches())
		{
			pouchRow.set("All pouches owned<br>(x" + pouchMultiplier + "/click)", pouchTip, false, true);
		}
		else
		{
			boolean affordable = points >= game.nextPouchCost();
			pouchRow.set(POUCH_NAMES[pouchLevel] + " (x2/click)<br>" + costText(game.nextPouchCost(), points),
				pouchTip, affordable, affordable);
		}

		String daeyaltTip = "<html>While active: ALL income x2 (clicks and idle)<br>for "
			+ DAEYALT_BOOST_SECONDS + " s, then " + (DAEYALT_COOLDOWN_SECONDS / 60) + " min cooldown.</html>";
		if (!game.isDaeyaltOwned())
		{
			daeyaltRow.button.setText("Buy");
			daeyaltRow.set("Daeyalt shard infusion<br>(x2 for " + DAEYALT_BOOST_SECONDS + " s) "
				+ costText(DAEYALT_COST, points), daeyaltTip, points >= DAEYALT_COST, points >= DAEYALT_COST);
		}
		else if (game.isDaeyaltActive(now))
		{
			daeyaltRow.button.setText("Active");
			daeyaltRow.set("Daeyalt boost ACTIVE: " + (game.getDaeyaltBoostEndMs() - now) / 1000 + " s",
				daeyaltTip, false, true);
		}
		else if (now < game.getDaeyaltCooldownEndMs())
		{
			daeyaltRow.button.setText("Wait");
			daeyaltRow.set("Daeyalt recharging: " + (game.getDaeyaltCooldownEndMs() - now) / 1000 + " s",
				daeyaltTip, false, false);
		}
		else
		{
			daeyaltRow.button.setText("Infuse");
			daeyaltRow.set("Daeyalt shard infusion ready", daeyaltTip, true, true);
		}

		// Building upgrades: rows for the ones on offer, the rest counted in the header
		int buildingUpgradesToBuy = 0;
		for (int b = 1; b < UPGRADE_NAMES.length; b++)
		{
			for (int k = 0; k < BUILDING_UPGRADES_PER_BUILDING; k++)
			{
				int idx = b * BUILDING_UPGRADES_PER_BUILDING + k;
				boolean show = !game.isBuildingUpgradeOwned(b, k) && game.isBuildingUpgradeOffered(b, k);
				buildingUpgradeRows[idx].panel.setVisible(show && buildingUpgradeSection.expanded);
				if (!show)
				{
					continue;
				}
				buildingUpgradesToBuy++;
				double cost = buildingUpgradeCost(b, k);
				boolean affordable = points >= cost;
				double zmi = b == ZMI_INDEX ? game.zmiYieldFactor() : 1;
				buildingUpgradeRows[idx].set(BUILDING_UPGRADE_NAMES[b][k] + "<br>" + costText(cost, points),
					"<html>" + UPGRADE_NAMES[b] + " output x2:<br>+"
					+ formatRate(game.buildingRate(b) * gm * zmi) + "/s right now.<br>Offered once "
					+ BUILDING_UPGRADE_COUNTS[k] + " are owned. One-off; resets on prestige.</html>",
					affordable, affordable);
			}
		}
		int buildingUpgradesOwned = game.ownedBuildingUpgradeCount();
		buildingUpgradeSection.header.setVisible(buildingUpgradesToBuy > 0 || buildingUpgradesOwned > 0);
		buildingUpgradeSection.setTitle("Building upgrades — " + buildingUpgradesOwned + " owned", buildingUpgradesToBuy);
		buildingUpgradeSection.header.setToolTipText("<html>Each doubles one building's output.<br>"
			+ "More appear at " + BUILDING_UPGRADE_COUNTS[1] + ", " + BUILDING_UPGRADE_COUNTS[2] + ", "
			+ BUILDING_UPGRADE_COUNTS[3] + " and " + BUILDING_UPGRADE_COUNTS[4] + " owned.</html>");

		// Synergies: rows for the ones on offer, the rest summed up in the header
		StringBuilder ownedSynergies = new StringBuilder();
		int synergiesToBuy = 0;
		for (int i = 0; i < SYNERGY_NAMES.length; i++)
		{
			boolean owned = game.isSynergyOwned(i);
			boolean show = !owned && game.isSynergyOffered(i);
			synergyRows[i].panel.setVisible(show && synergySection.expanded);
			synergiesToBuy += show ? 1 : 0;
			if (owned)
			{
				ownedSynergies.append("<br>").append(SYNERGY_NAMES[i]).append(": ").append(synergyEffect(i));
			}
			if (show)
			{
				boolean affordable = points >= SYNERGY_COSTS[i];
				synergyRows[i].set(SYNERGY_NAMES[i] + "<br>" + costText(SYNERGY_COSTS[i], points),
					"<html>" + synergyEffect(i) + ".<br>One-off purchase; resets on prestige.</html>",
					affordable, affordable);
			}
		}
		int synergiesOwned = game.ownedSynergyCount();
		synergySection.header.setVisible(synergiesToBuy > 0 || synergiesOwned > 0);
		synergySection.setTitle("Synergies — " + synergiesOwned + " of " + SYNERGY_NAMES.length + " active", synergiesToBuy);
		synergySection.header.setToolTipText(synergiesOwned > 0
			? "<html>Active synergies:" + ownedSynergies + "</html>"
			: "<html>One-off purchases that make buildings boost each other.<br>"
			+ "More appear as you buy bigger buildings.</html>");

		// Runespan perks: teased before the first ascension, usable after
		boolean showPerks = game.getAscensions() > 0;
		int unspent = game.unspentRunespanPoints();
		if (showPerks)
		{
			perkSection.setTitle("Runespan perks — " + unspent + " point(s)", 0);
			perkSection.header.setToolTipText(perkSection.expanded ? "Click to collapse" : "Click to expand");
		}
		else
		{
			perkSection.header.setText(html("??? — Ascend the Runespan to unlock"));
			perkSection.header.setToolTipText("<html>Reach Wrath runes and Ascend to earn Runespan points,<br>"
				+ "spent here on permanent perks.</html>");
		}
		for (int i = 0; i < PERK_NAMES.length; i++)
		{
			perkRows[i].panel.setVisible(showPerks && perkSection.expanded);
			if (!showPerks)
			{
				continue;
			}
			boolean maxed = game.isPerkMaxed(i);
			perkRows[i].set(PERK_NAMES[i] + " x" + game.getPerkCount(i)
				+ (maxed ? " (owned)" : "<br>Cost: 1 Runespan point"),
				"<html>" + PERK_DESCRIPTIONS[i] + "</html>", unspent >= 1 && !maxed, maxed || unspent >= 1);
		}

		// The last hour's income
		double[] rates = new double[incomeHistory.size()];
		boolean[] marks = new boolean[rates.length];
		for (int i = 0; i < rates.length; i++)
		{
			rates[i] = incomeHistory.rate(i);
			marks[i] = incomeHistory.prestigeAt(i);
		}
		incomeGraph.setData(rates, marks, IncomeHistory.CAPACITY, "Last hour",
			rates.length > 0 ? "peak +" + formatRate(incomeHistory.peak()) + "/s" : "");
		incomeGraph.setToolTipText("<html>Points per second, averaged over 30 s, on a log scale.<br>"
			+ "Gold lines: prestiges. Not saved; starts again when you log in.</html>");

		statsLabel.setText(html("Lifetime: " + format(game.getLifetimePoints()) + " points, "
			+ format(game.getTotalClicks()) + " clicks<br>Prestiges: " + game.getTotalPrestiges()
			+ ", Ascensions: " + game.getAscensions()
			+ "<br>Golden runes caught: " + game.getGoldenCaught() + "/" + game.getGoldenSeen()
			+ "<br>Crits landed: " + format(game.getCritCount())
			+ "<br>Achievement bonus: +" + Math.round((game.achievementMultiplier() - 1) * 100) + "%"
			+ "<br><br>Tip: Shift-click a Buy button to buy up to " + BULK_BUY_COUNT
			+ ", Ctrl-click to buy as many as you can afford."));

		// The way to the next prestige: a bar with the share done and a rough
		// time left, from the last minute's gains or the idle rate, whichever is higher
		double prestigeCost = game.prestigeCost();
		double fraction = points / prestigeCost;
		double perSecond = Math.max(rateMeter.perSecond(), idleIncome);
		String barText;
		if (fraction >= 1)
		{
			barText = game.isAscensionNext() ? "Ready to ascend!" : "Ready to prestige!";
		}
		else
		{
			barText = (int) (fraction * 100) + "%"
				+ (perSecond > 0 ? "  ·  ~" + NumberText.duration((prestigeCost - points) / perSecond) + " left" : "");
		}
		prestigeBar.setProgress(fraction, barText, game.isAscensionNext() ? GOLD : RuneStage.TIER_COLORS[tier + 1]);
		prestigeBar.setToolTipText("<html>" + format(points) + " of " + format(prestigeCost) + " points.<br>"
			+ "Time left is a guess from the last minute's income.</html>");

		// Two lines: action on top, full cost below — no hover needed to read it
		String prestigeLine = game.isAscensionNext()
			? "Ascend the Runespan" : "Prestige: " + RUNE_NAMES[tier + 1];
		prestigeButton.setText("<html><center>" + prestigeLine
			+ "<br>" + format(prestigeCost) + "</center></html>");
		prestigeButton.setToolTipText("Cost: " + format(prestigeCost) + " points");
		prestigeButton.setEnabled(game.canPrestige());
	}

	private void setRuneIcon()
	{
		int tier = game.getTier();
		if (tier == runeIconTier)
		{
			return;
		}
		runeIconTier = tier;
		AsyncBufferedImage img = itemManager.getImage(RUNE_ITEM_IDS[tier]);
		Runnable apply = () ->
		{
			runeButton.setSprite(img);
			stage.setRuneSprite(img);
		};
		apply.run();
		img.onLoaded(apply);
	}

	/**
	 * HTML labels don't wrap to the space they're given — they demand the width
	 * of their longest line, which pushed the Buy buttons out of the narrow
	 * sidebar. A fixed body width forces wrapping instead.
	 */
	private static String html(String inner)
	{
		// Narrower than before: shop rows now also fit a 22px item icon
		return "<html><body style='width:76px'>" + inner + "</body></html>";
	}

	/** For per-second/per-click rates, which can be fractional (e.g. 0.5/s). */
}
