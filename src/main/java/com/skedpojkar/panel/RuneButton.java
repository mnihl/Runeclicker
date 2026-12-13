package com.skedpojkar.panel;

import java.awt.Cursor;
import java.awt.Dimension;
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
 * Runeclicker's clickable rune: a custom-painted sprite with a smoothly
 * animated scale. Hover eases up to 110%, pressing dips to 90% (brightened),
 * releasing springs back — always expanding/shrinking around the center.
 */
class RuneButton extends JComponent
{
	/** Height of the strip at the bottom where the rune's name is written. */
	static final int LABEL_STRIP = 20;
	private final int runeSize;
	private final Runnable onClick;
	private BufferedImage sprite;
	private BufferedImage brightSprite;
	private String label = "";
	private boolean clickable;
	private boolean hovered;
	private boolean pressed;
	private double scale = 1.0;
	private double targetScale = 1.0;
	private final Timer anim = new Timer(16, e -> stepAnim());

	/**
	 * @param runeSize the sprite's drawn size in pixels at 100% scale
	 * @param onClick  run on a completed click while the button is clickable
	 */
	RuneButton(int runeSize, Runnable onClick)
	{
		this.runeSize = runeSize;
		this.onClick = onClick;
		setPreferredSize(new Dimension(120, 116));
		setMaximumSize(new Dimension(120, 116));
		setCursor(new Cursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				hovered = true;
				setTarget(1.1);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				hovered = false;
				pressed = false;
				setTarget(1.0);
			}

			@Override
			public void mousePressed(MouseEvent e)
			{
				if (!clickable)
				{
					return;
				}
				pressed = true;
				setTarget(0.9);
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				boolean wasPressed = pressed;
				pressed = false;
				setTarget(hovered ? 1.1 : 1.0);
				if (wasPressed && clickable && contains(e.getPoint()))
				{
					RuneButton.this.onClick.run();
				}
			}
		});
	}

	void setSprite(BufferedImage src)
	{
		// Copy into a plain ARGB buffer (drawn scaled at paint time) and
		// derive the brightened pressed-state version once
		BufferedImage buf = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = buf.createGraphics();
		g.drawImage(src, 0, 0, null);
		g.dispose();
		sprite = buf;
		brightSprite = new RescaleOp(new float[]{1.25f, 1.25f, 1.25f, 1f}, new float[4], null).filter(buf, null);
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
		setTarget(hovered ? 1.1 : 1.0);
	}

	/** Stops the animation timer; call when the panel is discarded. */
	void stop()
	{
		anim.stop();
	}

	private void setTarget(double target)
	{
		targetScale = target;
		if (!anim.isRunning())
		{
			anim.start();
		}
	}

	private void stepAnim()
	{
		scale += (targetScale - scale) * 0.25; // ease toward target
		if (Math.abs(scale - targetScale) < 0.004)
		{
			scale = targetScale;
			anim.stop();
		}
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

		int spriteArea = getHeight() - LABEL_STRIP;
		BufferedImage img = pressed && brightSprite != null ? brightSprite : sprite;
		if (img != null && clickable)
		{
			int size = (int) (runeSize * scale);
			g2.drawImage(img, (getWidth() - size) / 2, (spriteArea - size) / 2, size, size, null);
		}

		g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
		g2.setColor(getForeground());
		FontMetrics fm = g2.getFontMetrics();
		g2.drawString(label, (getWidth() - fm.stringWidth(label)) / 2, getHeight() - 5);
		g2.dispose();
	}
}
