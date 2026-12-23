package com.skedpojkar.panel;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** A slim bar showing how far the next prestige is, with a short text on it. */
class PrestigeBar extends JComponent
{
	private double fraction;
	private String text = "";
	private Color fill = Color.GRAY;

	PrestigeBar()
	{
		Ui.fixSize(this, 200, 18);
	}

	/** @param fraction 0 to 1 (clamped) */
	void setProgress(double fraction, String text, Color fill)
	{
		this.fraction = Ui.clamp(fraction);
		this.text = text;
		this.fill = fill;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = Ui.smooth(g);
		int w = getWidth();
		int h = getHeight();
		g2.setColor(new Color(24, 24, 24));
		g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 8, 8));
		if (fraction > 0)
		{
			Color top = fraction >= 1 ? fill.brighter() : fill;
			g2.setPaint(new GradientPaint(0, 1, top, 0, h - 1, top.darker().darker()));
			g2.fill(new RoundRectangle2D.Double(1, 1, Math.max(8, (w - 2) * fraction), h - 2, 7, 7));
		}
		g2.setColor(new Color(255, 255, 255, 40));
		g2.draw(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 8, 8));

		g2.setFont(Ui.font(Font.BOLD, 11));
		FontMetrics fm = g2.getFontMetrics();
		// Dark text where a pale fill sits behind the middle, white elsewhere
		double luminance = (0.3 * fill.getRed() + 0.59 * fill.getGreen() + 0.11 * fill.getBlue()) / 255;
		boolean pale = fraction >= 0.5 && luminance > 0.6;
		Ui.shadowText(g2, text, (w - fm.stringWidth(text)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2,
			pale ? new Color(20, 20, 20) : Color.WHITE, pale ? new Color(255, 255, 255, 120) : new Color(0, 0, 0, 190));
		g2.dispose();
	}
}
