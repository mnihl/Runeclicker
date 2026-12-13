package com.skedpojkar.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** A slim bar showing how far the next prestige is, with a short text on it. */
class PrestigeBar extends JComponent
{
	private static final Color TRACK = new Color(24, 24, 24);
	private double fraction;
	private String text = "";
	private Color fill = Color.GRAY;

	PrestigeBar()
	{
		Dimension size = new Dimension(200, 18);
		setPreferredSize(size);
		setMaximumSize(size);
	}

	/** @param fraction 0 to 1 (clamped) */
	void setProgress(double fraction, String text, Color fill)
	{
		this.fraction = Double.isNaN(fraction) ? 0 : Math.max(0, Math.min(1, fraction));
		this.text = text;
		this.fill = fill;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		int w = getWidth();
		int h = getHeight();
		g2.setColor(TRACK);
		g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 8, 8));
		if (fraction > 0)
		{
			double fw = Math.max(8, (w - 2) * fraction);
			Color top = fraction >= 1 ? fill.brighter() : fill;
			g2.setPaint(new GradientPaint(0, 1, top, 0, h - 1, top.darker().darker()));
			g2.fill(new RoundRectangle2D.Double(1, 1, fw, h - 2, 7, 7));
		}
		g2.setColor(new Color(255, 255, 255, 40));
		g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 8, 8));

		g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
		FontMetrics fm = g2.getFontMetrics();
		int x = (w - fm.stringWidth(text)) / 2;
		int y = (h + fm.getAscent() - fm.getDescent()) / 2;
		// Dark text where a pale fill sits behind the middle, white elsewhere
		boolean paleBehindText = fraction >= 0.5 && luminance(fill) > 0.6;
		g2.setColor(paleBehindText ? new Color(255, 255, 255, 120) : new Color(0, 0, 0, 190));
		g2.drawString(text, x + 1, y + 1);
		g2.setColor(paleBehindText ? new Color(20, 20, 20) : Color.WHITE);
		g2.drawString(text, x, y);
		g2.dispose();
	}

	private static double luminance(Color c)
	{
		return (0.3 * c.getRed() + 0.59 * c.getGreen() + 0.11 * c.getBlue()) / 255;
	}
}
