package com.skedpojkar.panel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;

/**
 * The golden rune, a gilded copy of the current rune with a ring showing the
 * time left; or the dark rune, a shadowed copy with a crimson glow. Clicking
 * catches it. The stage's timer repaints it.
 */
class GoldenRune extends JComponent
{
	static final int SIZE = 38;
	private static final int SPRITE = 26;
	private static final Color DARK_GLOW = new Color(200, 30, 70);
	/** The corners of the sparkle, a four-pointed star. */
	private static final double[][] STAR = {
		{0, -2}, {0.45, -0.45}, {2, 0}, {0.45, 0.45}, {0, 2}, {-0.45, 0.45}, {-2, 0}, {-0.45, -0.45},
	};

	private BufferedImage goldSprite;
	private BufferedImage darkSprite;
	private boolean dark;
	private long shownAtMs;
	private long visibleMs;

	GoldenRune(Runnable onCatch)
	{
		setSize(SIZE, SIZE);
		setVisible(false);
		setCursor(new Cursor(Cursor.HAND_CURSOR));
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

	void setSprite(BufferedImage src)
	{
		goldSprite = tint(src, false);
		darkSprite = tint(src, true);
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
				double lum = (0.3 * (argb >> 16 & 0xff) + 0.59 * (argb >> 8 & 0xff) + 0.11 * (argb & 0xff)) / 255;
				double l = dark ? 0.15 + 0.6 * lum : 0.35 + 0.85 * lum; // lifted, so dark sprites still shine
				int r = (int) Math.min(255, (dark ? 190 : 255) * l);
				int g = (int) Math.min(255, (dark ? 40 : 200) * l);
				int b = (int) Math.min(255, dark ? 120 * l : 40 * l + 30 * lum * lum);
				out.setRGB(x, y, argb & 0xff000000 | r << 16 | g << 8 | b);
			}
		}
		return out;
	}

	/** Shows up for {@code forMs}, golden (a safe reward) or dark (a gamble). */
	void appear(long nowMs, long forMs, boolean nowDark)
	{
		shownAtMs = nowMs;
		visibleMs = forMs;
		dark = nowDark;
		setToolTipText(dark
			? "A dark rune. Click it for a gamble, or let it fade."
			: "A golden rune! Click it before it fades.");
		setVisible(true);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = Ui.smooth(g);
		long t = System.currentTimeMillis() - shownAtMs;
		double phase = t / 1000.0;
		double cx = SIZE / 2.0;
		double cy = SIZE / 2.0 + Math.sin(phase * 3) * 1.5;

		// Pulsing halo
		Color glow = dark ? DARK_GLOW : Ui.GOLD;
		float halo = (float) (0.45 + 0.2 * Math.sin(phase * Math.PI * 2 * (dark ? 0.7 : 1.2)));
		g2.setPaint(new RadialGradientPaint((float) cx, (float) cy, SIZE / 2f,
			new float[]{0f, 1f}, new Color[]{Ui.alpha(glow, halo), Ui.alpha(glow, 0)}));
		g2.fill(new Ellipse2D.Double(0, 0, SIZE, SIZE));

		// Time left, as a ring that empties clockwise
		double left = Math.max(0, 1 - t / (double) visibleMs);
		g2.setStroke(new BasicStroke(2f));
		g2.setColor(Ui.alpha(glow, 0.8));
		g2.draw(new Arc2D.Double(2, 2, SIZE - 4, SIZE - 4, 90, 360 * left, Arc2D.OPEN));

		g2.drawImage(dark ? darkSprite : goldSprite,
			(int) (cx - SPRITE / 2.0), (int) (cy - SPRITE / 2.0), SPRITE, SPRITE, null);

		// A sparkle circling the rune
		double angle = phase * (dark ? -1.4 : 2.2);
		double r = 3 + 1.5 * Math.abs(Math.sin(phase * 5));
		Path2D star = new Path2D.Double();
		star.moveTo(cx + Math.cos(angle) * 12, cy + Math.sin(angle) * 12 - r * 2);
		for (double[] p : STAR)
		{
			star.lineTo(cx + Math.cos(angle) * 12 + r * p[0], cy + Math.sin(angle) * 12 + r * p[1]);
		}
		g2.setColor(dark ? new Color(255, 90, 110, 230) : new Color(255, 255, 230, 230));
		g2.fill(star);
		g2.dispose();
	}
}
