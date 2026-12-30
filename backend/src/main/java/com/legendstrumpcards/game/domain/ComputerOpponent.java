package com.legendstrumpcards.game.domain;

import java.util.List;
import java.util.Random;

import com.legendstrumpcards.legend.LegendStats;

public final class ComputerOpponent {

	private ComputerOpponent() {
	}

	public static OdiStat select(String difficulty, LegendStats card, long seed) {
		List<OdiStat> stats = List.of(
				OdiStat.MATCHES,
				OdiStat.RUNS,
				OdiStat.BATTING_AVERAGE,
				OdiStat.STRIKE_RATE,
				OdiStat.HUNDREDS,
				OdiStat.WICKETS,
				OdiStat.BOWLING_AVERAGE,
				OdiStat.ECONOMY,
				OdiStat.CATCHES);
		Random random = new Random(seed);
		if ("EASY".equalsIgnoreCase(difficulty)) {
			return stats.get(random.nextInt(stats.size()));
		}
		if ("MEDIUM".equalsIgnoreCase(difficulty)) {
			OdiStat strongest = strongest(card, stats);
			if (random.nextInt(100) < 75) {
				return strongest;
			}
			return stats.get(random.nextInt(stats.size()));
		}
		return strongest(card, stats);
	}

	private static OdiStat strongest(LegendStats card, List<OdiStat> stats) {
		OdiStat strongest = stats.get(0);
		java.math.BigDecimal strongestValue = OdiStat.MATCHES.valueFrom(card);
		for (OdiStat stat : stats) {
			java.math.BigDecimal value = stat.valueFrom(card);
			if (value != null && value.compareTo(strongestValue) > 0) {
				strongest = stat;
				strongestValue = value;
			}
		}
		return strongest;
	}
}
