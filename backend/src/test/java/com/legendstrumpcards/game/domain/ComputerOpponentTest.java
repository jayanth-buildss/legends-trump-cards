package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.legendstrumpcards.legend.Legend;
import com.legendstrumpcards.legend.LegendEra;
import com.legendstrumpcards.legend.LegendStats;
import com.legendstrumpcards.legend.Rarity;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ComputerOpponentTest {

	@Test
	void easyMediumAndHardAllSelectAConfiguredStat() {
		Legend legend = new Legend(
				"Test Player",
				"Test",
				"Batter",
				LegendEra.ERA_2000S,
				Rarity.CLASSIC,
				null,
				null,
				null,
				true);
		LegendStats stats = new LegendStats(
				legend, 100, 5000, new BigDecimal("50.00"), new BigDecimal("90.00"),
				10, 150, 100, new BigDecimal("30.00"), new BigDecimal("5.00"),
				50, 90, 70, 80, 85, 88);

		assertNotNull(ComputerOpponent.select("EASY", stats, 101));
		assertNotNull(ComputerOpponent.select("MEDIUM", stats, 102));
		assertNotNull(ComputerOpponent.select("HARD", stats, 103));
	}

	@Test
	void nullBowlingStatsAreSafe() {
		Legend legend = new Legend(
				"Null Bowling Player",
				"Test",
			"Batter",
				LegendEra.ERA_2000S,
				Rarity.CLASSIC,
				null,
				null,
				null,
				true);
		LegendStats stats = new LegendStats(
				legend, 50, 2000, new BigDecimal("40.00"), new BigDecimal("80.00"),
				2, 120, 0, null, null,
				20, 75, 20, 70, 60, 72);

		assertNotNull(ComputerOpponent.select("HARD", stats, 104));
	}
}
