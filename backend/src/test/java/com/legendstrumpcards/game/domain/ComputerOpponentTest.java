package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.legend.Legend;
import com.legendstrumpcards.legend.LegendEra;
import com.legendstrumpcards.legend.LegendStats;
import com.legendstrumpcards.legend.Rarity;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

	@Test
	void hardAiPicksHighestDeckPercentileAndIsDeterministic() {
		CardDto eliteBatter = new CardDto(1L, "Batter", "India", "BATTER", "2010S", "2010S",
				250, 14000, new BigDecimal("58.00"), new BigDecimal("94.00"), 45, 200, true,
				2, null, null, 120, 95, 16, 85, 92, 88);
		CardDto poolA = new CardDto(2L, "Pool A", "Aus", "BOWLER", "2010S", "2010S",
				120, 1200, new BigDecimal("18.00"), new BigDecimal("72.00"), 0, 40, false,
				200, new BigDecimal("25.00"), new BigDecimal("4.80"), 30, 30, 86, 40, 62, 72);
		CardDto poolB = new CardDto(3L, "Pool B", "Eng", "ALL_ROUNDER", "2010S", "2010S",
				150, 3500, new BigDecimal("30.00"), new BigDecimal("85.00"), 2, 110, false,
				140, new BigDecimal("29.00"), new BigDecimal("5.00"), 45, 55, 72, 55, 70, 68);

		assertEquals(0.0, ComputerOpponent.winPercentile(OdiStat.BOWLING_AVERAGE, eliteBatter, List.of(poolA, poolB)));
		OdiStat first = ComputerOpponent.select("HARD", eliteBatter, List.of(poolA, poolB), 777L);
		OdiStat second = ComputerOpponent.select("HARD", eliteBatter, List.of(poolA, poolB), 777L);
		assertEquals(first, second);
		assertEquals(1.0, ComputerOpponent.winPercentile(first, eliteBatter, List.of(poolA, poolB)));
	}
}
