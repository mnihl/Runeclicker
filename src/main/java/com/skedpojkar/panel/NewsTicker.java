package com.skedpojkar.panel;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.Timer;

/** One short headline at a time, up to two lines, sliding up when the next one arrives. */
class NewsTicker extends JComponent
{
	private static final int SLIDE_MS = 450;

	private String current = "";
	private String previous = "";
	private long switchedAtMs;
	private final Timer anim = new Timer(30, e -> step());

	NewsTicker()
	{
		setPreferredSize(new Dimension(200, 34));
		setForeground(new Color(170, 170, 170));
	}

	void showHeadline(String headline)
	{
		if (headline == null || headline.equals(current))
		{
			return;
		}
		previous = current;
		current = headline;
		switchedAtMs = System.currentTimeMillis();
		anim.start();
		setToolTipText(headline);
	}

	void stop()
	{
		anim.stop();
	}

	private void step()
	{
		if (System.currentTimeMillis() - switchedAtMs >= SLIDE_MS)
		{
			anim.stop();
		}
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = Ui.smooth(g);
		g2.setColor(new Color(255, 255, 255, 30));
		g2.drawLine(0, 0, getWidth(), 0);
		g2.clipRect(0, 1, getWidth(), getHeight() - 1);
		g2.setFont(Ui.font(Font.ITALIC, 11));
		g2.setColor(getForeground());
		double t = Ui.clamp((System.currentTimeMillis() - switchedAtMs) / (double) SLIDE_MS);
		double eased = 1 - Math.pow(1 - t, 3);
		drawLines(g2, previous, (int) (-eased * getHeight()), 1 - eased);
		drawLines(g2, current, (int) ((1 - eased) * getHeight()), eased);
		g2.dispose();
	}

	private void drawLines(Graphics2D g2, String text, int offsetY, double alpha)
	{
		g2.setComposite(AlphaComposite.SrcOver.derive((float) alpha));
		FontMetrics fm = g2.getFontMetrics();
		List<String> lines = wrap(text, fm, getWidth() - 4);
		int y = offsetY + (getHeight() - lines.size() * fm.getHeight()) / 2 + fm.getAscent();
		for (String line : lines)
		{
			g2.drawString(line, (getWidth() - fm.stringWidth(line)) / 2, y);
			y += fm.getHeight();
		}
	}

	/** Word-wraps to at most two lines, ending in "..." if it doesn't fit. */
	private static List<String> wrap(String text, FontMetrics fm, int width)
	{
		int split = text.length();
		while (split > 0 && fm.stringWidth(text.substring(0, split)) > width)
		{
			split = text.lastIndexOf(' ', split - 1);
		}
		if (split <= 0 || split == text.length())
		{
			return List.of(text);
		}
		String rest = text.substring(split + 1);
		if (fm.stringWidth(rest) > width)
		{
			while (rest.length() > 1 && fm.stringWidth(rest + "...") > width)
			{
				rest = rest.substring(0, rest.length() - 1);
			}
			rest = rest.trim() + "...";
		}
		return List.of(text.substring(0, split), rest);
	}
}
