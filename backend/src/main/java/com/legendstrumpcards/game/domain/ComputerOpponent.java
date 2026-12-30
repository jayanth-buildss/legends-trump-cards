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
		Integer strongestRating = ratingFor(strongest, card);
		for (OdiStat stat : stats) {
			Integer rating = ratingFor(stat, card);
			if (rating != null && (strongestRating == null || rating > strongestRating)) {
				strongest = stat;
				strongestRating = rating;
			}
		}
		return strongest;
	}

	private static Integer ratingFor(OdiStat stat, LegendStats card) {
		return switch (stat) {
			case MATCHES, RUNS, BATTING_AVERAGE, STRIKE_RATE,
					HUNDREDS, HIGHEST_SCORE -> card.getBattingRating();
			case WICKETS, BOWLING_AVERAGE, ECONOMY -> card.getBowlingRating();
			case CATCHES -> card.getFieldingRating();
		};
	}
}
