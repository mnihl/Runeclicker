package com.skedpojkar.panel;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * The clickable rune. It eases up to 110% on hover, dips to 90% (brightened)
 * while pressed and springs back on release.
 */
class RuneButton extends JComponent
{
	/** Height of the strip at the bottom where the rune's name is written. */
	static final int LABEL_STRIP = 20;
	/** The sprite's drawn size at 100% scale, larger than the native 36x32. */
	private static final int RUNE_SIZE = 76;

	private BufferedImage sprite;
	private BufferedImage brightSprite;
	private String label = "";
	private boolean clickable;
	private boolean hovered;
	private boolean pressed;
	private double scale = 1;
	private final Timer anim = new Timer(16, e -> stepAnim());

	/** @param onClick run on a completed click while the button is clickable */
	RuneButton(Runnable onClick)
	{
		Ui.fixSize(this, 120, 116);
		setCursor(new Cursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				hovered = true;
				anim.start();
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				hovered = false;
				pressed = false;
				anim.start();
			}

			@Override
			public void mousePressed(MouseEvent e)
			{
				pressed = clickable;
				anim.start();
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				boolean clicked = pressed && clickable && contains(e.getPoint());
				pressed = false;
				anim.start();
				if (clicked)
				{
					onClick.run();
				}
			}
		});
	}

	void setSprite(BufferedImage src)
	{
		// RescaleOp needs a plain ARGB copy
		sprite = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = sprite.createGraphics();
		g.drawImage(src, 0, 0, null);
		g.dispose();
		brightSprite = new RescaleOp(new float[]{1.25f, 1.25f, 1.25f, 1f}, new float[4], null).filter(sprite, null);
		repaint();
	}

	void setState(String newLabel, boolean nowClickable)
	{
		label = newLabel;
		clickable = nowClickable;
		repaint();
	}

	/** Pops the rune in from small, for the prestige effect. */
	void popIn()
	{
		scale = 0.3;
		anim.start();
	}

	/** Stops the animation timer; call when the panel is discarded. */
	void stop()
	{
		anim.stop();
	}

	private void stepAnim()
	{
		double target = pressed ? 0.9 : hovered ? 1.1 : 1;
		scale += (target - scale) * 0.25; // ease toward target
		if (Math.abs(scale - target) < 0.004)
		{
			scale = target;
			anim.stop();
		}
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		if (clickable)
		{
			int size = (int) (RUNE_SIZE * scale);
			g2.drawImage(pressed ? brightSprite : sprite,
				(getWidth() - size) / 2, (getHeight() - LABEL_STRIP - size) / 2, size, size, null);
		}
		g2.setFont(Ui.font(Font.BOLD, 13));
		g2.setColor(getForeground());
		FontMetrics fm = g2.getFontMetrics();
		g2.drawString(label, (getWidth() - fm.stringWidth(label)) / 2, getHeight() - 5);
		g2.dispose();
	}
}
