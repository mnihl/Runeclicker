package com.skedpojkar.panel;

import java.awt.BorderLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import lombok.extern.slf4j.Slf4j;

/**
 * Shows a random fact from the bundled facts.txt (one fact per line, # for
 * comments). Edit that file to grow the pool; no code change needed.
 */
@Slf4j
public class FactsPanel extends JPanel
{
	static final String FACTS_RESOURCE = "/com/skedpojkar/facts.txt";

	private final List<String> facts = loadFacts();
	private final JTextArea factArea = new JTextArea();
	private final Random random = new Random();

	private final com.skedpojkar.achievements.AchievementManager achievements;

	public FactsPanel(com.skedpojkar.achievements.AchievementManager achievements)
	{
		this.achievements = achievements;
		setLayout(new BorderLayout(0, 8));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		factArea.setLineWrap(true);
		factArea.setWrapStyleWord(true);
		factArea.setEditable(false);
		factArea.setOpaque(false);

		JButton nextButton = new JButton("Another fact!");
		nextButton.addActionListener(e ->
		{
			// Only user-requested facts count toward Scholar (not the one
			// shown automatically when the panel opens)
			achievements.count(com.skedpojkar.achievements.Achievement.SCHOLAR);
			showRandomFact();
		});

		add(factArea, BorderLayout.CENTER);
		add(nextButton, BorderLayout.SOUTH);

		showRandomFact();
	}

	private void showRandomFact()
	{
		factArea.setText(facts.get(random.nextInt(facts.size())));
	}

	/** Reads the bundled facts; never empty, so the tab always has something to show. */
	static List<String> loadFacts()
	{
		List<String> loaded = new ArrayList<>();
		InputStream in = FactsPanel.class.getResourceAsStream(FACTS_RESOURCE);
		if (in != null)
		{
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
			{
				loaded = parseFacts(reader.lines().collect(Collectors.toList()));
			}
			catch (IOException | UncheckedIOException e)
			{
				log.warn("Could not read the facts file", e);
			}
		}
		if (loaded.isEmpty())
		{
			loaded.add("No facts today. That's a fact.");
		}
		return loaded;
	}

	/** The facts among these lines: trimmed, without blank lines and # comments. */
	static List<String> parseFacts(List<String> lines)
	{
		List<String> facts = new ArrayList<>();
		for (String line : lines)
		{
			String fact = line.trim();
			if (!fact.isEmpty() && !fact.startsWith("#"))
			{
				facts.add(fact);
			}
		}
		return facts;
	}
}
