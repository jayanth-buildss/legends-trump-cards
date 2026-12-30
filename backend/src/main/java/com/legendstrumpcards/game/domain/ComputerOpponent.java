package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.legend.domain.LegendStats;

/**
 * Single server-authoritative AI stat selector using pure StatComparator deck percentiles.
 * Never depends on sub-ratings and never peeks at the opponent's hidden current card.
 */
public final class ComputerOpponent {

	private static final List<OdiStat> ALL_STATS = List.of(
			OdiStat.MATCHES,
			OdiStat.RUNS,
			OdiStat.BATTING_AVERAGE,
			OdiStat.STRIKE_RATE,
			OdiStat.HUNDREDS,
			OdiStat.HIGHEST_SCORE,
			OdiStat.WICKETS,
			OdiStat.BOWLING_AVERAGE,
			OdiStat.ECONOMY,
			OdiStat.CATCHES);

	private ComputerOpponent() {
	}

	/** Convenience overload operating directly on LegendStats. */
	public static OdiStat select(String difficulty, LegendStats card, long seed) {
		CardDto dto = new CardDto(
				0L, "", "", "", "", "",
				card.getMatches(), card.getRuns(), card.getBattingAverage(), card.getStrikeRate(),
				card.getHundreds(), card.getHighestScore(), card.isHighestScoreNotOut(),
				card.getWickets(), card.getBowlingAverage(), card.getEconomy(), card.getCatches(),
				card.getOverallRating());
		return select(difficulty, dto, List.of(), seed);
	}

	/**
	 * Selects a stat using deck-percentile strength without inspecting the opponent's current card.
	 * - EASY: random usable stat.
	 * - MEDIUM: picks among the top 3 percentile stats against the reference pool.
	 * - HARD: picks the highest percentile stat against the reference pool (unseen deck cards).
	 */
	public static OdiStat select(String difficulty, CardDto card, List<CardDto> referencePool, long seed) {
		List<OdiStat> usable = ALL_STATS.stream()
				.filter(stat -> valueOf(stat, card) != null)
				.toList();
		if (usable.isEmpty()) {
			return OdiStat.RUNS;
		}
		Random random = new Random(seed);
		if ("EASY".equalsIgnoreCase(difficulty) || referencePool.isEmpty()) {
			return usable.get(random.nextInt(usable.size()));
		}

		List<ScoredStat> ranked = new ArrayList<>();
		for (OdiStat stat : usable) {
			ranked.add(new ScoredStat(stat, winPercentile(stat, card, referencePool)));
		}
		ranked.sort(Comparator.comparingDouble(ScoredStat::score).reversed()
				.thenComparingInt(s -> ALL_STATS.indexOf(s.stat())));

		if ("MEDIUM".equalsIgnoreCase(difficulty)) {
			int window = Math.min(3, ranked.size());
			return ranked.get(random.nextInt(window)).stat();
		}
		return ranked.get(0).stat();
	}

	public static double winPercentile(OdiStat stat, CardDto card, List<CardDto> pool) {
		BigDecimal mine = valueOf(stat, card);
		if (mine == null || pool.isEmpty()) {
			return 0.0;
		}
		boolean myNotOut = Boolean.TRUE.equals(card.highestScoreNotOut());
		double wins = 0.0;
		int compared = 0;
		for (CardDto other : pool) {
			BigDecimal theirs = valueOf(stat, other);
			StatComparator.Result res = stat == OdiStat.HIGHEST_SCORE
					? StatComparator.compareHighestScore(mine, myNotOut, theirs, Boolean.TRUE.equals(other.highestScoreNotOut()))
					: StatComparator.compare(stat, mine, theirs);
			if (res == StatComparator.Result.LEFT) wins += 1.0;
			else if (res == StatComparator.Result.TIE) wins += 0.5;
			compared++;
		}
		return compared == 0 ? 0.0 : wins / compared;
	}

	public static BigDecimal valueOf(OdiStat stat, CardDto c) {
		return switch (stat) {
			case MATCHES -> c.matches() == null ? null : BigDecimal.valueOf(c.matches());
			case RUNS -> c.runs() == null ? null : BigDecimal.valueOf(c.runs());
			case BATTING_AVERAGE -> c.battingAverage();
			case STRIKE_RATE -> c.strikeRate();
			case HUNDREDS -> c.hundreds() == null ? null : BigDecimal.valueOf(c.hundreds());
			case HIGHEST_SCORE -> c.highestScore() == null ? null : BigDecimal.valueOf(c.highestScore());
			case WICKETS -> c.wickets() == null ? null : BigDecimal.valueOf(c.wickets());
			case BOWLING_AVERAGE -> c.bowlingAverage();
			case ECONOMY -> c.economy();
			case CATCHES -> c.catches() == null ? null : BigDecimal.valueOf(c.catches());
		};
	}

	private record ScoredStat(OdiStat stat, double score) {}
}
