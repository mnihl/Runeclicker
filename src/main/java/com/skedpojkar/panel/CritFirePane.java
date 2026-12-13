package com.skedpojkar.panel;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * Hosts Runeclicker's rune button and paints crit fire over it: flame-colored
 * embers (plus the occasional tiny fire-rune sprite) rise from the rune,
 * drift, and fade out over ~a second.
 */
class CritFirePane extends JPanel
{
	private static final Color[] COLORS = {
		new Color(255, 69, 0), new Color(255, 140, 0),
		new Color(255, 200, 60), new Color(255, 90, 40),
		new Color(220, 50, 30),
	};

	private final ItemManager itemManager;
	private final Random random;
	// x, y, xVelocity, yVelocity, colorIndex, life (1.0 -> 0), isIcon (0/1)
	private final List<double[]> particles = new ArrayList<>();
	private final Timer animator = new Timer(30, e -> step());
	private Image fireIcon;
	private boolean fireIconRequested;

	CritFirePane(ItemManager itemManager, Random random)
	{
		super(new GridBagLayout());
		this.itemManager = itemManager;
		this.random = random;
		setOpaque(false);
		Dimension size = new Dimension(180, 140);
		setPreferredSize(size);
		setMaximumSize(size);
	}

	/** Sends up a burst of embers from the rune. */
	void burst()
	{
		// Load the fire-rune sprite on first use
		if (!fireIconRequested)
		{
			fireIconRequested = true;
			AsyncBufferedImage img = itemManager.getImage(ItemID.FIRERUNE);
			Runnable apply = () -> fireIcon = img.getScaledInstance(14, 14, Image.SCALE_SMOOTH);
			apply.run();
			img.onLoaded(apply);
		}
		double cx = getWidth() / 2.0;
		double cy = getHeight() / 2.0;
		for (int i = 0; i < 24; i++)
		{
			boolean icon = random.nextInt(5) == 0; // ~20% are fire-rune sprites
			particles.add(new double[]{
				cx + (random.nextDouble() - 0.5) * 60, // spread across the rune
				cy + 10 + random.nextDouble() * 15,    // start near its base
				(random.nextDouble() - 0.5) * 1.6,     // slight sideways drift
				-(1.5 + random.nextDouble() * 2.5),    // rising
				random.nextInt(COLORS.length),
				0.8 + random.nextDouble() * 0.4,
				icon ? 1 : 0,
			});
		}
		if (!animator.isRunning())
		{
			animator.start();
		}
	}

	/** Stops the animation timer; call when the panel is discarded. */
	void stop()
	{
		animator.stop();
		particles.clear();
	}

	private void step()
	{
		for (Iterator<double[]> it = particles.iterator(); it.hasNext(); )
		{
			double[] p = it.next();
			p[0] += p[2] + Math.sin(p[1] * 0.15) * 0.6; // flicker/wobble as it rises
			p[1] += p[3];
			p[3] -= 0.05; // buoyancy: embers accelerate upward slightly
			p[5] -= 0.04;
			if (p[5] <= 0)
			{
				it.remove();
			}
		}
		if (particles.isEmpty())
		{
			animator.stop();
		}
		repaint();
	}

	@Override
	public void paint(Graphics g)
	{
		super.paint(g); // children (the rune button) first, fire on top
		Graphics2D g2 = (Graphics2D) g.create();
		for (double[] p : particles)
		{
			g2.setComposite(AlphaComposite.getInstance(
				AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, p[5]))));
			if (p[6] == 1 && fireIcon != null)
			{
				g2.drawImage(fireIcon, (int) p[0], (int) p[1], null);
			}
			else
			{
				g2.setColor(COLORS[(int) p[4]]);
				int size = 2 + (int) (p[5] * 4);
				g2.fillOval((int) p[0], (int) p[1], size, size);
			}
		}
		g2.dispose();
	}
}
