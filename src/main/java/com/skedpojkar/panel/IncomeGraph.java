package com.skedpojkar.panel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.JComponent;

/**
 * A small line graph of Runeclicker income over the last hour, on a log
 * scale (income grows by orders of magnitude). New points come in on the
 * right; prestiges are marked with gold lines. The panel hands in the data.
 */
class IncomeGraph extends JComponent
{
	private static final Color LINE = new Color(110, 220, 120);
	private static final Color FILL = new Color(110, 220, 120, 45);
	private static final Color MARK = new Color(255, 205, 40, 130);
	private static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
	private static final int TOP = 14;

	private double[] rates = new double[0];
	private boolean[] marks = new boolean[0];
	private int slots = 1;
	private String caption = "";
	private String right = "";

	IncomeGraph()
	{
		Dimension size = new Dimension(190, 60);
		setPreferredSize(size);
		setMaximumSize(size);
	}

	/**
	 * @param rates  points per second, oldest first
	 * @param marks  true where a prestige happened
	 * @param slots  how many points fill the whole width
	 */
	void setData(double[] rates, boolean[] marks, int slots, String caption, String right)
	{
		this.rates = rates;
		this.marks = marks;
		this.slots = Math.max(2, slots);
		this.caption = caption;
		this.right = right;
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
		g2.setColor(new Color(255, 255, 255, 12));
		g2.fillRoundRect(0, 0, w, h, 6, 6);

		g2.setFont(SMALL);
		FontMetrics fm = g2.getFontMetrics();
		g2.setColor(new Color(170, 170, 170));
		// The peak wins when both don't fit
		if (fm.stringWidth(caption) + fm.stringWidth(right) + 12 <= w)
		{
			g2.drawString(caption, 4, fm.getAscent() + 1);
		}
		g2.drawString(right, w - 4 - fm.stringWidth(right), fm.getAscent() + 1);

		int plotTop = TOP + 2;
		int plotBottom = h - 3;
		if (rates.length < 2)
		{
			String wait = "A point every 30 s...";
			g2.drawString(wait, (w - fm.stringWidth(wait)) / 2, (plotTop + plotBottom + fm.getAscent()) / 2);
			g2.dispose();
			return;
		}

		// Log scale between the smallest and largest positive values, at least
		// one power of ten tall so a flat income draws as a flat line
		double max = 0;
		double min = Double.MAX_VALUE;
		for (double r : rates)
		{
			max = Math.max(max, r);
			if (r > 0)
			{
				min = Math.min(min, r);
			}
		}
		if (max <= 0)
		{
			min = 1;
			max = 10;
		}
		double hi = Math.log10(max);
		double lo = Math.min(Math.log10(min), hi - 1);

		double step = (w - 4) / (double) (slots - 1);
		double x0 = w - 2 - (rates.length - 1) * step;
		Path2D line = new Path2D.Double();
		for (int i = 0; i < rates.length; i++)
		{
			double x = x0 + i * step;
			double v = rates[i] > 0 ? Math.log10(rates[i]) : lo;
			double y = plotBottom - (v - lo) / (hi - lo) * (plotBottom - plotTop);
			if (i == 0)
			{
				line.moveTo(x, y);
			}
			else
			{
				line.lineTo(x, y);
			}
			if (marks[i])
			{
				g2.setColor(MARK);
				g2.drawLine((int) x, plotTop, (int) x, plotBottom);
			}
		}
		Path2D area = new Path2D.Double(line);
		area.lineTo(x0 + (rates.length - 1) * step, plotBottom);
		area.lineTo(x0, plotBottom);
		area.closePath();
		g2.setColor(FILL);
		g2.fill(area);
		g2.setColor(LINE);
		g2.setStroke(new BasicStroke(1.5f));
		g2.draw(line);
		g2.dispose();
	}
}
