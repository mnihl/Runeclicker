package com.skedpojkar.panel;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;
import lombok.AllArgsConstructor;

/**
 * The stage the rune sits on. Behind the rune it paints a glow in the rune's
 * colour, over it floating "+N" numbers, crit embers and the prestige ring,
 * and it hosts the golden (or dark) rune. One timer animates everything and
 * only runs while something is moving.
 */
class RuneStage extends JPanel
{
	/** The glow colour of each rune tier, in the order of RUNE_NAMES. */
	private static final int[] TIER_COLORS = {
		0xcde1f0, 0xff9632, 0x3c8cff, 0xaa783c, 0xff551e, 0x8ca0f0, 0xf5dc50, 0xff7814,
		0xbec8ff, 0x46cd5a, 0x5a78ff, 0xd2d2dc, 0xd71923, 0xaf6ee1, 0xd2285f,
	};

	private static final int MORPH_MS = 800;
	private static final int MAX_FLOATERS = 24;
	private static final int GLOW_RADIUS = 64;

	/** A "+N" rising from the rune. */
	@AllArgsConstructor
	private static final class Floater
	{
		final double x;
		double y;
		final String text;
		final Color color;
		final boolean big;
		double life;
	}

	/** A spark from a crit, or a tiny copy of the rune. */
	@AllArgsConstructor
	private static final class Ember
	{
		double x;
		double y;
		final double xSpeed;
		double ySpeed;
		final Color color;
		double life;
		final boolean sprite;
	}

	private final RuneButton runeButton;
	private final GoldenRune golden;
	private final Random random;
	private final List<Ember> embers = new ArrayList<>();
	private final List<Floater> floaters = new ArrayList<>();
	private final Timer animator = new Timer(30, e -> step());
	private BufferedImage runeSprite;
	private boolean active;
	private Color glowColor = tierColor(0);
	private Color morphFrom = glowColor;
	private long morphStartMs;
	private double glowBoost;

	RuneStage(RuneButton runeButton, Random random, Runnable onGoldenCaught)
	{
		super(null);
		this.runeButton = runeButton;
		this.random = random;
		setOpaque(false);
		Ui.fixSize(this, 200, 128);
		setMinimumSize(getPreferredSize());
		golden = new GoldenRune(onGoldenCaught);
		// Added first, so it is drawn on top of the rune and gets the click
		add(golden);
		add(runeButton);
	}

	static Color tierColor(int tier)
	{
		return new Color(TIER_COLORS[tier]);
	}

	@Override
	public void doLayout()
	{
		Dimension b = runeButton.getPreferredSize();
		runeButton.setBounds((getWidth() - b.width) / 2, (getHeight() - b.height) / 2, b.width, b.height);
	}

	private double centerX()
	{
		return runeButton.getX() + runeButton.getWidth() / 2.0;
	}

	/** The middle of the rune sprite, above the button's label. */
	private double centerY()
	{
		return runeButton.getY() + (runeButton.getHeight() - RuneButton.LABEL_STRIP) / 2.0;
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
		morphFrom = currentGlow();
		glowColor = color;
		morphStartMs = System.currentTimeMillis();
		glowBoost = 1;
		animator.start();
	}

	/** Brightens the glow briefly; call on every click. */
	void pulse()
	{
		glowBoost = Math.min(1, glowBoost + 0.3);
		animator.start();
	}

	/** A number floating up from the rune. Big ones are for crits and golden runes. */
	void floatText(String text, Color color, boolean big)
	{
		if (floaters.size() >= MAX_FLOATERS)
		{
			floaters.remove(0);
		}
		floaters.add(new Floater(centerX() + (random.nextDouble() - 0.5) * 50,
			centerY() - 18 + random.nextDouble() * 10, text, color, big, 1));
		animator.start();
	}

	/** The current rune's sprite, copied by the golden and dark runes and some embers. */
	void setRuneSprite(BufferedImage sprite)
	{
		golden.setSprite(sprite);
		runeSprite = sprite;
	}

	/** Sends up a burst of embers from the rune (crits), in shades of its colour. */
	void burst()
	{
		Color c = glowColor;
		Color[] shades = {c, c.brighter(), mix(c, Color.WHITE, 0.45), mix(c, Color.BLACK, 0.3), mix(c, new Color(255, 200, 60), 0.3)};
		for (int i = 0; i < 24; i++)
		{
			boolean sprite = random.nextInt(5) == 0; // about one in five
			embers.add(new Ember(
				centerX() + (random.nextDouble() - 0.5) * 60, // spread across the rune
				centerY() + 10 + random.nextDouble() * 15,    // start near its base
				(random.nextDouble() - 0.5) * 1.6,            // slight sideways drift
				-(1.5 + random.nextDouble() * 2.5),           // rising
				shades[random.nextInt(shades.length)],
				0.8 + random.nextDouble() * 0.4,
				sprite));
		}
		animator.start();
	}

	/**
	 * Shows the golden (or dark) rune for {@code visibleMs} at a random spot to
	 * the left or right of the rune, where it can't hide behind it.
	 */
	void showGolden(long visibleMs, boolean dark)
	{
		int clear = 44; // half the rune at full hover size, plus a little
		int leftRoom = (int) centerX() - clear - GoldenRune.SIZE;
		int rightStart = (int) centerX() + clear;
		int rightRoom = getWidth() - rightStart - GoldenRune.SIZE;
		int x = random.nextBoolean()
			? random.nextInt(Math.max(1, leftRoom))
			: rightStart + random.nextInt(Math.max(1, rightRoom));
		int y = random.nextInt(Math.max(1, getHeight() - GoldenRune.SIZE - RuneButton.LABEL_STRIP));
		golden.setLocation(x, y);
		golden.appear(System.currentTimeMillis(), visibleMs, dark);
		animator.start();
	}

	void hideGolden()
	{
		golden.setVisible(false);
	}

	boolean isGoldenShowing()
	{
		return golden.isVisible();
	}

	/** Stops the animation; call when the panel is discarded. */
	void stop()
	{
		animator.stop();
	}

	// ---- Animation ----

	private void step()
	{
		for (Ember e : embers)
		{
			e.x += e.xSpeed + Math.sin(e.y * 0.15) * 0.6; // flicker/wobble as it rises
			e.y += e.ySpeed;
			e.ySpeed -= 0.05; // buoyancy: embers accelerate upward slightly
			e.life -= 0.04;
		}
		embers.removeIf(e -> e.life <= 0);
		for (Floater f : floaters)
		{
			f.y -= f.big ? 0.9 : 1.3;
			f.life -= f.big ? 0.018 : 0.028;
		}
		floaters.removeIf(f -> f.life <= 0);
		glowBoost = glowBoost < 0.01 ? 0 : glowBoost * 0.92;
		if (embers.isEmpty() && floaters.isEmpty() && glowBoost == 0 && morphProgress() == 1 && !golden.isVisible())
		{
			animator.stop();
		}
		repaint();
	}

	/** How far the prestige effect is, 1 when it is over. */
	private double morphProgress()
	{
		return Ui.clamp((System.currentTimeMillis() - morphStartMs) / (double) MORPH_MS);
	}

	private Color currentGlow()
	{
		return mix(morphFrom, glowColor, morphProgress());
	}

	private static Color mix(Color a, Color b, double t)
	{
		return new Color(
			(int) (a.getRed() + (b.getRed() - a.getRed()) * t),
			(int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			(int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}

	// ---- Painting ----

	private Ellipse2D circle(double radius)
	{
		return new Ellipse2D.Double(centerX() - radius, centerY() - radius, radius * 2, radius * 2);
	}

	/** The glow, behind the rune. */
	@Override
	protected void paintComponent(Graphics g)
	{
		if (!active)
		{
			return;
		}
		Graphics2D g2 = Ui.smooth(g);
		Color color = currentGlow();
		double strength = 0.32 + 0.4 * glowBoost;
		g2.setPaint(new RadialGradientPaint((float) centerX(), (float) centerY(), GLOW_RADIUS,
			new float[]{0f, 0.45f, 1f},
			new Color[]{Ui.alpha(color, strength), Ui.alpha(color, strength * 0.4), Ui.alpha(color, 0)}));
		g2.fill(circle(GLOW_RADIUS));
		g2.dispose();
	}

	@Override
	public void paint(Graphics g)
	{
		super.paint(g); // glow, then the rune and golden rune
		Graphics2D g2 = Ui.smooth(g);

		// Prestige: a ring of light expanding from the rune
		double t = morphProgress();
		if (t < 1)
		{
			g2.setStroke(new BasicStroke((float) (5 * (1 - t) + 1)));
			g2.setColor(Ui.alpha(mix(Color.WHITE, glowColor, t), 1 - t));
			g2.draw(circle(18 + t * 90));
		}

		for (Ember e : embers)
		{
			g2.setComposite(AlphaComposite.SrcOver.derive((float) Ui.clamp(e.life)));
			if (e.sprite)
			{
				g2.drawImage(runeSprite, (int) e.x, (int) e.y, 14, 14, null);
			}
			else
			{
				g2.setColor(e.color);
				int size = 2 + (int) (e.life * 4);
				g2.fillOval((int) e.x, (int) e.y, size, size);
			}
		}

		for (Floater f : floaters)
		{
			// Fully visible for the first half of its life, then fading
			g2.setComposite(AlphaComposite.SrcOver.derive((float) Ui.clamp(f.life * 2)));
			g2.setFont(Ui.font(Font.BOLD, f.big ? 16 : 12));
			int width = g2.getFontMetrics().stringWidth(f.text);
			int x = (int) Math.max(2, Math.min(getWidth() - width - 2, f.x - width / 2.0));
			Ui.shadowText(g2, f.text, x, (int) f.y, f.color, new Color(0, 0, 0, 200));
		}
		g2.dispose();
	}
}
