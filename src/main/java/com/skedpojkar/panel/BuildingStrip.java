package com.skedpojkar.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.stream.IntStream;
import javax.swing.JComponent;

/** The buildings you own as rows of item icons, each with its count in the corner. */
class BuildingStrip extends JComponent
{
	private static final int CELL = 30;
	private static final int ICON = 22;
	private static final int PER_ROW = 6;

	private final String[] names;
	private final Image[] icons;
	private int[] counts = {};
	private int[] owned = {}; // which buildings to show, in order

	/** @param names one per building; index 0 (the talisman) is never shown */
	BuildingStrip(String[] names)
	{
		this.names = names;
		this.icons = new Image[names.length];
		setToolTipText(""); // turns tooltips on; the text comes from getToolTipText(MouseEvent)
	}

	void setIcon(int idx, Image icon)
	{
		icons[idx] = icon;
	}

	void setCounts(int[] counts)
	{
		this.counts = counts;
		owned = IntStream.range(1, counts.length).filter(i -> counts[i] > 0).toArray();
		revalidate();
		repaint();
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(PER_ROW * CELL, (owned.length + PER_ROW - 1) / PER_ROW * CELL);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return getPreferredSize();
	}

	private int rowLeft(int row)
	{
		return (getWidth() - Math.min(PER_ROW, owned.length - row * PER_ROW) * CELL) / 2;
	}

	@Override
	public String getToolTipText(MouseEvent e)
	{
		int row = e.getY() / CELL;
		int x = e.getX() - rowLeft(row);
		int n = row * PER_ROW + x / CELL;
		return x < 0 || x >= PER_ROW * CELL || n >= owned.length ? null : names[owned[n]] + " x" + counts[owned[n]];
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = Ui.smooth(g);
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF); // crisp cells
		g2.setFont(Ui.font(Font.BOLD, 10));
		FontMetrics fm = g2.getFontMetrics();
		for (int n = 0; n < owned.length; n++)
		{
			int x = rowLeft(n / PER_ROW) + n % PER_ROW * CELL;
			int y = n / PER_ROW * CELL;
			g2.setColor(new Color(255, 255, 255, 14));
			g2.fillRoundRect(x + 1, y + 1, CELL - 2, CELL - 2, 6, 6);
			g2.drawImage(icons[owned[n]], x + (CELL - ICON) / 2, y + 2, ICON, ICON, null);
			String count = String.valueOf(counts[owned[n]]);
			Ui.shadowText(g2, count, x + CELL - 2 - fm.stringWidth(count), y + CELL - 3, Color.YELLOW, Color.BLACK);
		}
		g2.dispose();
	}
}
