package com.skedpojkar.panel;

import com.skedpojkar.clicker.IncomeHistory;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.stream.IntStream;
import javax.swing.JComponent;

/**
 * A line graph of the income history on a log scale (income grows by orders of
 * magnitude). New points come in on the right; gold lines mark prestiges.
 */
class IncomeGraph extends JComponent
{
	private static final Color LINE = new Color(110, 220, 120);
	private static final String CAPTION = "Last hour";
	private static final int PLOT_TOP = 16;

	private final IncomeHistory history;
	private String peak = "";

	IncomeGraph(IncomeHistory history)
	{
		this.history = history;
		Ui.fixSize(this, 190, 60);
	}

	/** Redraws the graph with this text for its peak. */
	void refresh(String peak)
	{
		this.peak = peak;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = Ui.smooth(g);
		int w = getWidth();
		int bottom = getHeight() - 3;
		g2.setColor(new Color(255, 255, 255, 12));
		g2.fillRoundRect(0, 0, w, getHeight(), 6, 6);

		g2.setFont(Ui.font(Font.PLAIN, 10));
		FontMetrics fm = g2.getFontMetrics();
		g2.setColor(new Color(170, 170, 170));
		// The peak wins when both don't fit
		if (fm.stringWidth(CAPTION) + fm.stringWidth(peak) + 12 <= w)
		{
			g2.drawString(CAPTION, 4, fm.getAscent() + 1);
		}
		g2.drawString(peak, w - 4 - fm.stringWidth(peak), fm.getAscent() + 1);

		int size = history.size();
		if (size < 2)
		{
			String wait = "A point every 30 s...";
			g2.drawString(wait, (w - fm.stringWidth(wait)) / 2, (PLOT_TOP + bottom + fm.getAscent()) / 2);
			g2.dispose();
			return;
		}

		// From the smallest to the largest positive value, at least one power of
		// ten tall so a flat income draws as a flat line
		double hi = history.peak() > 0 ? Math.log10(history.peak()) : 1;
		double lo = Math.min(hi - 1, IntStream.range(0, size).mapToDouble(history::rate)
			.filter(r -> r > 0).map(Math::log10).min().orElse(0));

		double step = (w - 4) / (double) (IncomeHistory.CAPACITY - 1);
		double x0 = w - 2 - (size - 1) * step;
		Path2D line = new Path2D.Double();
		Path2D area = new Path2D.Double();
		area.moveTo(x0, bottom);
		for (int i = 0; i < size; i++)
		{
			double x = x0 + i * step;
			double v = history.rate(i) > 0 ? Math.log10(history.rate(i)) : lo;
			double y = bottom - (v - lo) / (hi - lo) * (bottom - PLOT_TOP);
			if (i == 0)
			{
				line.moveTo(x, y);
			}
			else
			{
				line.lineTo(x, y);
			}
			area.lineTo(x, y);
			if (history.prestigeAt(i))
			{
				g2.setColor(Ui.alpha(Ui.GOLD, 0.51));
				g2.drawLine((int) x, PLOT_TOP, (int) x, bottom);
			}
		}
		area.lineTo(x0 + (size - 1) * step, bottom);
		area.closePath();
		g2.setColor(Ui.alpha(LINE, 0.18));
		g2.fill(area);
		g2.setColor(LINE);
		g2.setStroke(new BasicStroke(1.5f));
		g2.draw(line);
		g2.dispose();
	}
}
