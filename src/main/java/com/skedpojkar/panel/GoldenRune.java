package com.skedpojkar.panel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;

/**
 * The golden rune: a gilded copy of the current rune that appears at a
 * random spot on the rune stage, bobs, sparkles and shows how long is left
 * as a shrinking ring. Clicking it catches it. The same component shows the
 * dark rune, a shadowed copy with a crimson glow. The stage's timer repaints it.
 */
class GoldenRune extends JComponent
{
	static final int SIZE = 38;
	private static final int SPRITE = 26;
	private static final Color GOLD = new Color(255, 205, 40);
	private static final Color DARK_GLOW = new Color(200, 30, 70);

	private BufferedImage goldSprite;
	private BufferedImage darkSprite;
	private boolean dark;
	private long shownAtMs;
	private long visibleMs = 1;

	GoldenRune(Runnable onCatch)
	{
		setSize(SIZE, SIZE);
		setCursor(new Cursor(Cursor.HAND_CURSOR));
		setToolTipText("A golden rune! Click it before it fades.");
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (isVisible())
				{
					onCatch.run();
				}
			}
		});
	}

	/** Makes the gilded and the shadowed copy of the rune sprite. */
	void setSprite(BufferedImage src)
	{
		goldSprite = tint(src, false);
		darkSprite = tint(src, true);
		repaint();
	}

	/** Golden (a safe reward) or dark (a gamble). */
	void setDark(boolean nowDark)
	{
		dark = nowDark;
		setToolTipText(dark
			? "A dark rune. Click it for a gamble, or let it fade."
			: "A golden rune! Click it before it fades.");
		repaint();
	}

	/** The sprite's brightness kept, its colour turned to gold, or to a dark crimson. */
	private static BufferedImage tint(BufferedImage src, boolean dark)
	{
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++)
		{
			for (int x = 0; x < src.getWidth(); x++)
			{
				int argb = src.getRGB(x, y);
				int a = argb >>> 24;
				if (a == 0)
				{
					continue;
				}
				double lum = (0.3 * (argb >> 16 & 0xff) + 0.59 * (argb >> 8 & 0xff) + 0.11 * (argb & 0xff)) / 255;
				int r;
				int g;
				int b;
				if (dark)
				{
					double l = 0.15 + 0.6 * lum;
					r = (int) Math.min(255, 190 * l);
					g = (int) Math.min(255, 40 * l);
					b = (int) Math.min(255, 120 * l);
				}
				else
				{
					double l = 0.35 + 0.85 * lum; // lift it so dark runes still shine
					r = (int) Math.min(255, 255 * l);
					g = (int) Math.min(255, 200 * l);
					b = (int) Math.min(255, 40 * l + 30 * lum * lum);
				}
				out.setRGB(x, y, a << 24 | r << 16 | g << 8 | b);
			}
		}
		return out;
	}

	void appear(long nowMs, long forMs)
	{
		shownAtMs = nowMs;
		visibleMs = Math.max(1, forMs);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		long t = System.currentTimeMillis() - shownAtMs;
		double phase = t / 1000.0;
		double cx = SIZE / 2.0;
		double cy = SIZE / 2.0 + Math.sin(phase * 3) * 1.5;

		// Pulsing halo
		Color glow = dark ? DARK_GLOW : GOLD;
		float halo = (float) (0.45 + 0.2 * Math.sin(phase * Math.PI * 2 * (dark ? 0.7 : 1.2)));
		g2.setPaint(new RadialGradientPaint((float) cx, (float) cy, SIZE / 2f,
			new float[]{0f, 1f},
			new Color[]{alpha(glow, halo), alpha(glow, 0)}));
		g2.fill(new Ellipse2D.Double(0, 0, SIZE, SIZE));

		// Time left, as a ring that empties clockwise
		double left = Math.max(0, 1 - t / (double) visibleMs);
		g2.setStroke(new BasicStroke(2f));
		g2.setColor(alpha(glow, 0.8));
		g2.draw(new Arc2D.Double(2, 2, SIZE - 4, SIZE - 4, 90, 360 * left, Arc2D.OPEN));

		BufferedImage sprite = dark ? darkSprite : goldSprite;
		if (sprite != null)
		{
			g2.drawImage(sprite, (int) (cx - SPRITE / 2.0), (int) (cy - SPRITE / 2.0), SPRITE, SPRITE, null);
		}
		else
		{
			g2.setColor(glow);
			g2.fill(new Ellipse2D.Double(cx - 10, cy - 10, 20, 20));
		}

		// A sparkle circling the rune (a slower, redder one for a dark rune)
		double angle = phase * (dark ? -1.4 : 2.2);
		drawSparkle(g2, cx + Math.cos(angle) * 12, cy + Math.sin(angle) * 12,
			3 + 1.5 * Math.abs(Math.sin(phase * 5)), dark ? new Color(255, 90, 110, 230) : new Color(255, 255, 230, 230));
		g2.dispose();
	}

	private static Color alpha(Color c, double a)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * Math.max(0, Math.min(1, a))));
	}

	private static void drawSparkle(Graphics2D g2, double x, double y, double r, Color color)
	{
		Path2D star = new Path2D.Double();
		star.moveTo(x, y - r * 2);
		star.lineTo(x + r * 0.45, y - r * 0.45);
		star.lineTo(x + r * 2, y);
		star.lineTo(x + r * 0.45, y + r * 0.45);
		star.lineTo(x, y + r * 2);
		star.lineTo(x - r * 0.45, y + r * 0.45);
		star.lineTo(x - r * 2, y);
		star.lineTo(x - r * 0.45, y - r * 0.45);
		star.closePath();
		g2.setColor(color);
		g2.fill(star);
	}
}
