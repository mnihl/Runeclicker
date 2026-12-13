package com.skedpojkar.panel;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * The stage Runeclicker's rune sits on. Behind the rune it paints a glow in
 * the current rune's colour (brighter for a moment after each click, and
 * crossfading with a flash ring on prestige). Over it, it paints floating
 * "+N" numbers and crit embers in the rune's colour, and it hosts the golden
 * (or dark) rune when one shows up.
 *
 * It needs nothing from RuneLite: sprites are handed in, so it can be drawn
 * outside the client for previews. One timer animates everything and only
 * runs while something is moving.
 */
class RuneStage extends JPanel
{
	/** The glow colour of each rune tier, Air to Wrath. */
	static final Color[] TIER_COLORS = {
		new Color(205, 225, 240), // Air
		new Color(255, 150, 50),  // Mind
		new Color(60, 140, 255),  // Water
		new Color(170, 120, 60),  // Earth
		new Color(255, 85, 30),   // Fire
		new Color(140, 160, 240), // Body
		new Color(245, 220, 80),  // Cosmic
		new Color(255, 120, 20),  // Chaos
		new Color(190, 200, 255), // Astral
		new Color(70, 205, 90),   // Nature
		new Color(90, 120, 255),  // Law
		new Color(210, 210, 220), // Death
		new Color(215, 25, 35),   // Blood
		new Color(175, 110, 225), // Soul
		new Color(210, 40, 95),   // Wrath
	};

	private static final int MORPH_MS = 800;
	private static final int MAX_FLOATERS = 24;
	static final int STAGE_WIDTH = 200;
	static final int STAGE_HEIGHT = 128;

	/** A "+N" rising from the rune. */
	private static final class Floater
	{
		double x;
		double y;
		final String text;
		final Color color;
		final boolean big;
		double life = 1;

		Floater(double x, double y, String text, Color color, boolean big)
		{
			this.x = x;
			this.y = y;
			this.text = text;
			this.color = color;
			this.big = big;
		}
	}

	private final RuneButton runeButton;
	private final GoldenRune golden;
	private final Random random;
	// x, y, xVelocity, yVelocity, colorIndex, life (1.0 -> 0), isIcon (0/1)
	private final List<double[]> embers = new ArrayList<>();
	private Color[] emberColors = emberPalette(TIER_COLORS[0]);
	private final List<Floater> floaters = new ArrayList<>();
	private final Timer animator = new Timer(30, e -> step());
	private Image emberIcon;
	private boolean active;
	private Color glowColor = TIER_COLORS[0];
	private Color morphFrom;
	private long morphStartMs;
	private double glowBoost;

	RuneStage(RuneButton runeButton, Random random, Runnable onGoldenCaught)
	{
		super(null);
		this.runeButton = runeButton;
		this.random = random;
		setOpaque(false);
		Dimension size = new Dimension(STAGE_WIDTH, STAGE_HEIGHT);
		setPreferredSize(size);
		setMinimumSize(size);
		setMaximumSize(size);
		golden = new GoldenRune(onGoldenCaught);
		golden.setVisible(false);
		// Added first, so it is drawn on top of the rune and gets the click
		add(golden);
		add(runeButton);
	}

	@Override
	public void doLayout()
	{
		Dimension b = runeButton.getPreferredSize();
		runeButton.setBounds((getWidth() - b.width) / 2, (getHeight() - b.height) / 2, b.width, b.height);
	}

	/** The middle of the rune sprite (the button keeps a strip for its label at the bottom). */
	private double[] runeCenter()
	{
		Rectangle b = runeButton.getBounds();
		return new double[]{b.x + b.width / 2.0, b.y + (b.height - RuneButton.LABEL_STRIP) / 2.0};
	}

	// ---- What the panel calls ----

	/** Glow on or off (off while logged out). */
	void setActive(boolean nowActive)
	{
		active = nowActive;
		repaint();
	}

	/** Sets the glow colour at once, without the prestige effect. */
	void setGlowColor(Color color)
	{
		glowColor = color;
		repaint();
	}

	/** The prestige effect: a flash ring and a crossfade to the new rune's colour. */
	void morphTo(Color color)
	{
		morphFrom = currentGlow(System.currentTimeMillis());
		glowColor = color;
		morphStartMs = System.currentTimeMillis();
		glowBoost = 1;
		animate();
	}

	/** Brightens the glow briefly; call on every click. */
	void pulse()
	{
		glowBoost = Math.min(1, glowBoost + 0.3);
		animate();
	}

	/** A number floating up from the rune. Big ones are for crits and golden runes. */
	void floatText(String text, Color color, boolean big)
	{
		double[] c = runeCenter();
		if (floaters.size() >= MAX_FLOATERS)
		{
			floaters.remove(0);
		}
		floaters.add(new Floater(c[0] + (random.nextDouble() - 0.5) * 50, c[1] - 18 + random.nextDouble() * 10,
			text, color, big));
		animate();
	}

	/** The current rune's sprite: the golden and dark runes are tinted copies, and some crit embers are tiny copies. */
	void setRuneSprite(java.awt.image.BufferedImage sprite)
	{
		golden.setSprite(sprite);
		emberIcon = sprite;
	}

	/** Five shades of the rune's colour for crit embers. */
	private static Color[] emberPalette(Color c)
	{
		return new Color[]{c, c.brighter(), mix(c, Color.WHITE, 0.45), mix(c, Color.BLACK, 0.3), mix(c, new Color(255, 200, 60), 0.3)};
	}

	/** Sends up a burst of embers from the rune (crits), in the rune's colour. */
	void burst()
	{
		emberColors = emberPalette(glowColor);
		double[] c = runeCenter();
		for (int i = 0; i < 24; i++)
		{
			boolean icon = random.nextInt(5) == 0; // ~20% are fire-rune sprites
			embers.add(new double[]{
				c[0] + (random.nextDouble() - 0.5) * 60, // spread across the rune
				c[1] + 10 + random.nextDouble() * 15,    // start near its base
				(random.nextDouble() - 0.5) * 1.6,       // slight sideways drift
				-(1.5 + random.nextDouble() * 2.5),      // rising
				random.nextInt(5),
				0.8 + random.nextDouble() * 0.4,
				icon ? 1 : 0,
			});
		}
		animate();
	}

	/**
	 * Shows the golden (or dark) rune for {@code visibleMs} at a random spot to
	 * the left or right of the rune, where it can't hide behind it.
	 */
	void showGolden(long visibleMs, boolean dark)
	{
		golden.setDark(dark);
		double[] c = runeCenter();
		int clear = 44; // half the rune at full hover size, plus a little
		int leftRoom = (int) c[0] - clear - GoldenRune.SIZE;
		int rightStart = (int) c[0] + clear;
		int rightRoom = getWidth() - rightStart - GoldenRune.SIZE;
		int x = random.nextBoolean()
			? random.nextInt(Math.max(1, leftRoom))
			: rightStart + random.nextInt(Math.max(1, rightRoom));
		int y = random.nextInt(Math.max(1, getHeight() - GoldenRune.SIZE - RuneButton.LABEL_STRIP));
		golden.setBounds(x, y, GoldenRune.SIZE, GoldenRune.SIZE);
		golden.appear(System.currentTimeMillis(), visibleMs);
		golden.setVisible(true);
		animate();
	}

	void hideGolden()
	{
		golden.setVisible(false);
		repaint();
	}

	boolean isGoldenShowing()
	{
		return golden.isVisible();
	}

	/** Stops the animation; call when the panel is discarded. */
	void stop()
	{
		animator.stop();
		embers.clear();
		floaters.clear();
	}

	// ---- Animation ----

	private void animate()
	{
		if (!animator.isRunning())
		{
			animator.start();
		}
	}

	private void step()
	{
		for (Iterator<double[]> it = embers.iterator(); it.hasNext(); )
		{
			double[] p = it.next();
			p[0] += p[2] + Math.sin(p[1] * 0.15) * 0.6; // flicker/wobble as it rises
			p[1] += p[3];
			p[3] -= 0.05; // buoyancy: embers accelerate upward slightly
			p[5] -= 0.04;
			if (p[5] <= 0)
			{
				it.remove();
			}
		}
		for (Iterator<Floater> it = floaters.iterator(); it.hasNext(); )
		{
			Floater f = it.next();
			f.y -= f.big ? 0.9 : 1.3;
			f.life -= f.big ? 0.018 : 0.028;
			if (f.life <= 0)
			{
				it.remove();
			}
		}
		glowBoost = glowBoost < 0.01 ? 0 : glowBoost * 0.92;
		boolean morphing = morphStartMs > 0 && System.currentTimeMillis() - morphStartMs < MORPH_MS;
		if (!morphing)
		{
			morphStartMs = 0;
		}
		if (embers.isEmpty() && floaters.isEmpty() && glowBoost == 0 && !morphing && !golden.isVisible())
		{
			animator.stop();
		}
		repaint();
	}

	private Color currentGlow(long now)
	{
		if (morphStartMs == 0 || morphFrom == null)
		{
			return glowColor;
		}
		double t = Math.min(1, (now - morphStartMs) / (double) MORPH_MS);
		return mix(morphFrom, glowColor, t);
	}

	private static Color mix(Color a, Color b, double t)
	{
		return new Color(
			(int) (a.getRed() + (b.getRed() - a.getRed()) * t),
			(int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			(int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}

	private static Color alpha(Color c, double a)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * Math.max(0, Math.min(1, a))));
	}

	// ---- Painting ----

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		if (!active)
		{
			return;
		}
		// The glow, behind the rune
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		long now = System.currentTimeMillis();
		double[] c = runeCenter();
		Color color = currentGlow(now);
		float radius = 64;
		double strength = 0.32 + 0.4 * glowBoost;
		g2.setPaint(new RadialGradientPaint((float) c[0], (float) c[1], radius,
			new float[]{0f, 0.45f, 1f},
			new Color[]{alpha(color, strength), alpha(color, strength * 0.4), alpha(color, 0)}));
		g2.fill(new java.awt.geom.Ellipse2D.Double(c[0] - radius, c[1] - radius, radius * 2, radius * 2));
		g2.dispose();
	}

	@Override
	public void paint(Graphics g)
	{
		super.paint(g); // glow, then the rune and golden rune
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		// Prestige: a ring of light expanding from the rune
		long now = System.currentTimeMillis();
		if (morphStartMs > 0)
		{
			double t = Math.min(1, (now - morphStartMs) / (double) MORPH_MS);
			double[] c = runeCenter();
			double r = 18 + t * 90;
			g2.setStroke(new BasicStroke((float) (5 * (1 - t) + 1)));
			g2.setColor(alpha(mix(Color.WHITE, glowColor, t), 1 - t));
			g2.draw(new java.awt.geom.Ellipse2D.Double(c[0] - r, c[1] - r, r * 2, r * 2));
		}

		for (double[] p : embers)
		{
			g2.setComposite(AlphaComposite.getInstance(
				AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, p[5]))));
			if (p[6] == 1 && emberIcon != null)
			{
				g2.drawImage(emberIcon, (int) p[0], (int) p[1], 14, 14, null);
			}
			else
			{
				g2.setColor(emberColors[(int) p[4]]);
				int size = 2 + (int) (p[5] * 4);
				g2.fillOval((int) p[0], (int) p[1], size, size);
			}
		}

		Font small = new Font(Font.SANS_SERIF, Font.BOLD, 12);
		Font big = new Font(Font.SANS_SERIF, Font.BOLD, 16);
		for (Floater f : floaters)
		{
			// Fully visible for the first half of its life, then fading
			float a = (float) Math.max(0, Math.min(1, f.life * 2));
			g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
			g2.setFont(f.big ? big : small);
			FontMetrics fm = g2.getFontMetrics();
			int x = (int) Math.max(2, Math.min(getWidth() - fm.stringWidth(f.text) - 2, f.x - fm.stringWidth(f.text) / 2.0));
			int y = (int) f.y;
			g2.setColor(new Color(0, 0, 0, 200));
			g2.drawString(f.text, x + 1, y + 1);
			g2.setColor(f.color);
			g2.drawString(f.text, x, y);
		}
		g2.dispose();
	}
}
