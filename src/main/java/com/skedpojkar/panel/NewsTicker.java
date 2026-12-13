package com.skedpojkar.panel;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Runeclicker's news ticker: one short headline at a time, up to two lines,
 * sliding up when the next one arrives. The panel decides what to show and
 * when; this only draws it.
 */
class NewsTicker extends JComponent
{
	private static final int SLIDE_MS = 450;
	private static final Font FONT = new Font(Font.SANS_SERIF, Font.ITALIC, 11);

	private String current = "";
	private String previous;
	private long switchedAtMs;
	private final Timer anim = new Timer(30, e -> step());

	NewsTicker()
	{
		Dimension size = new Dimension(200, 34);
		setPreferredSize(size);
		setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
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
		if (!anim.isRunning())
		{
			anim.start();
		}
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
			previous = null;
			anim.stop();
		}
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setColor(new Color(255, 255, 255, 30));
		g2.drawLine(0, 0, getWidth(), 0);
		g2.clipRect(0, 1, getWidth(), getHeight() - 1);
		g2.setFont(FONT);
		double t = previous == null ? 1 : Math.min(1, (System.currentTimeMillis() - switchedAtMs) / (double) SLIDE_MS);
		double eased = 1 - Math.pow(1 - t, 3);
		int h = getHeight();
		if (previous != null && !previous.isEmpty())
		{
			drawLines(g2, previous, (int) (-eased * h), 1 - eased);
		}
		drawLines(g2, current, (int) ((1 - eased) * h), eased);
		g2.dispose();
	}

	private void drawLines(Graphics2D g2, String text, int offsetY, double alpha)
	{
		g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, alpha))));
		FontMetrics fm = g2.getFontMetrics();
		List<String> lines = wrap(text, fm, getWidth() - 4, 2);
		int lineH = fm.getHeight();
		int y = offsetY + (getHeight() - lines.size() * lineH) / 2 + fm.getAscent();
		g2.setColor(getForeground());
		for (String line : lines)
		{
			g2.drawString(line, (getWidth() - fm.stringWidth(line)) / 2, y);
			y += lineH;
		}
	}

	/** Word-wraps to at most {@code maxLines}, ending in "..." if it doesn't fit. */
	static List<String> wrap(String text, FontMetrics fm, int width, int maxLines)
	{
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		String[] words = text.split(" ");
		for (int i = 0; i < words.length; i++)
		{
			String candidate = line.length() == 0 ? words[i] : line + " " + words[i];
			if (fm.stringWidth(candidate) <= width || line.length() == 0)
			{
				line.setLength(0);
				line.append(candidate);
				continue;
			}
			if (lines.size() == maxLines - 1)
			{
				// Last line: squeeze in what fits
				String rest = line + " " + String.join(" ", java.util.Arrays.copyOfRange(words, i, words.length));
				while (rest.length() > 1 && fm.stringWidth(rest + "...") > width)
				{
					rest = rest.substring(0, rest.length() - 1);
				}
				lines.add(rest.trim() + "...");
				return lines;
			}
			lines.add(line.toString());
			line.setLength(0);
			line.append(words[i]);
		}
		if (line.length() > 0)
		{
			lines.add(line.toString());
		}
		return lines;
	}
}
