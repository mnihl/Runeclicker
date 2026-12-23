package com.skedpojkar.panel;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JScrollPane;

/** Small helpers shared by the sidebar's components. */
final class Ui
{
	static final Color GOLD = new Color(255, 205, 40);

	private Ui()
	{
	}

	static Font font(int style, int size)
	{
		return new Font(Font.SANS_SERIF, style, size);
	}

	static double clamp(double value)
	{
		return value > 0 ? Math.min(1, value) : 0; // 0 for NaN too
	}

	static Color alpha(Color c, double a)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * clamp(a)));
	}

	static void fixSize(JComponent c, int width, int height)
	{
		Dimension size = new Dimension(width, height);
		c.setPreferredSize(size);
		c.setMaximumSize(size);
	}

	/** A copy of {@code g} that draws smoothly; dispose of it after use. */
	static Graphics2D smooth(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		return g2;
	}

	/** Text with a one-pixel shadow. */
	static void shadowText(Graphics2D g2, String text, int x, int y, Color color, Color shadow)
	{
		g2.setColor(shadow);
		g2.drawString(text, x + 1, y + 1);
		g2.setColor(color);
		g2.drawString(text, x, y);
	}

	/** A borderless pane that only scrolls vertically. */
	static JScrollPane scroll(Component content)
	{
		JScrollPane scroll = new JScrollPane(content,
			JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		return scroll;
	}
}
