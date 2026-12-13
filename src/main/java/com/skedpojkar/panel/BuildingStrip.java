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
import javax.swing.JComponent;

/**
 * A row of the buildings you own, each as its item icon with the count in
 * the corner like an OSRS item stack (yellow, white from 100K, green from
 * 10M). Wraps onto more rows when needed; empty until the first building.
 */
class BuildingStrip extends JComponent
{
	private static final int CELL = 30;
	private static final int ICON = 22;
	private static final int PER_ROW = 6;
	private final String[] names;
	private final Image[] icons;
	private int[] counts;

	/** @param names one per building; index 0 (the talisman) is never shown */
	BuildingStrip(String[] names)
	{
		this.names = names;
		this.icons = new Image[names.length];
		this.counts = new int[names.length];
		setToolTipText(""); // turns tooltips on; the text comes from getToolTipText(MouseEvent)
	}

	void setIcon(int idx, Image icon)
	{
		icons[idx] = icon;
		repaint();
	}

	void setCounts(int[] newCounts)
	{
		int rowsBefore = rows();
		counts = newCounts.clone();
		if (rows() != rowsBefore)
		{
			revalidate();
		}
		repaint();
	}

	private int perRow()
	{
		return PER_ROW;
	}

	private int owned()
	{
		int owned = 0;
		for (int i = 1; i < counts.length; i++)
		{
			owned += counts[i] > 0 ? 1 : 0;
		}
		return owned;
	}

	private int rows()
	{
		return (owned() + perRow() - 1) / perRow();
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(PER_ROW * CELL, rows() * CELL);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return getPreferredSize();
	}

	/** The building drawn in cell {@code n}, or -1. */
	private int buildingAt(int n)
	{
		int seen = 0;
		for (int i = 1; i < counts.length; i++)
		{
			if (counts[i] > 0 && seen++ == n)
			{
				return i;
			}
		}
		return -1;
	}

	private int rowLeft(int row)
	{
		int inRow = Math.min(perRow(), owned() - row * perRow());
		return (getWidth() - inRow * CELL) / 2;
	}

	@Override
	public String getToolTipText(MouseEvent e)
	{
		int row = e.getY() / CELL;
		int col = (e.getX() - rowLeft(row)) / CELL;
		if (col < 0 || col >= perRow() || e.getX() < rowLeft(row))
		{
			return null;
		}
		int b = buildingAt(row * perRow() + col);
		return b < 0 ? null : names[b] + " x" + counts[b];
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
		FontMetrics fm = g2.getFontMetrics();
		int n = 0;
		for (int i = 1; i < counts.length; i++)
		{
			if (counts[i] <= 0)
			{
				continue;
			}
			int row = n / perRow();
			int x = rowLeft(row) + (n % perRow()) * CELL;
			int y = row * CELL;
			g2.setColor(new Color(255, 255, 255, 14));
			g2.fillRoundRect(x + 1, y + 1, CELL - 2, CELL - 2, 6, 6);
			if (icons[i] != null)
			{
				g2.drawImage(icons[i], x + (CELL - ICON) / 2, y + 2, ICON, ICON, null);
			}
			String text = stackText(counts[i]);
			int tx = x + CELL - 2 - fm.stringWidth(text);
			int ty = y + CELL - 3;
			g2.setColor(Color.BLACK);
			g2.drawString(text, tx + 1, ty + 1);
			g2.setColor(stackColor(counts[i]));
			g2.drawString(text, tx, ty);
			n++;
		}
		g2.dispose();
	}

	/** OSRS stack style: 1234, 100K, 10M. */
	static String stackText(int count)
	{
		if (count >= 10_000_000)
		{
			return count / 1_000_000 + "M";
		}
		if (count >= 100_000)
		{
			return count / 1_000 + "K";
		}
		return String.valueOf(count);
	}

	static Color stackColor(int count)
	{
		if (count >= 10_000_000)
		{
			return new Color(0, 255, 128);
		}
		return count >= 100_000 ? Color.WHITE : new Color(255, 255, 0);
	}
}
