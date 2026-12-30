package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;
import java.util.Map;

import com.legendstrumpcards.legend.domain.LegendStats;

public enum OdiStat {
	MATCHES(false),
	RUNS(false),
	BATTING_AVERAGE(false),
	STRIKE_RATE(false),
	HUNDREDS(false),
	HIGHEST_SCORE(false),
	WICKETS(false),
	BOWLING_AVERAGE(true),
	ECONOMY(true),
	CATCHES(false);

	private final boolean lowerIsBetter;

	OdiStat(boolean lowerIsBetter) {
		this.lowerIsBetter = lowerIsBetter;
	}

	public boolean isLowerIsBetter() {
		return lowerIsBetter;
	}

	public static StatComparator.Result compare(OdiStat stat, BigDecimal left, BigDecimal right) {
		if (left == null && right == null) {
			return StatComparator.Result.TIE;
		}
		if (left == null) {
			return StatComparator.Result.RIGHT;
		}
		if (right == null) {
			return StatComparator.Result.LEFT;
		}
		int comparison = left.compareTo(right);
		if (comparison == 0) {
			return StatComparator.Result.TIE;
		}
		boolean leftWins = stat.lowerIsBetter ? comparison < 0 : comparison > 0;
		return leftWins ? StatComparator.Result.LEFT : StatComparator.Result.RIGHT;
	}

	public BigDecimal valueFrom(LegendStats stats) {
		return switch (this) {
			case MATCHES -> stats.getMatches() == null ? null : BigDecimal.valueOf(stats.getMatches());
			case RUNS -> stats.getRuns() == null ? null : BigDecimal.valueOf(stats.getRuns());
			case BATTING_AVERAGE -> stats.getBattingAverage();
			case STRIKE_RATE -> stats.getStrikeRate();
			case HUNDREDS -> stats.getHundreds() == null ? null : BigDecimal.valueOf(stats.getHundreds());
			case HIGHEST_SCORE -> stats.getHighestScore() == null ? null : BigDecimal.valueOf(stats.getHighestScore());
			case WICKETS -> stats.getWickets() == null ? null : BigDecimal.valueOf(stats.getWickets());
			case BOWLING_AVERAGE -> stats.getBowlingAverage();
			case ECONOMY -> stats.getEconomy();
			case CATCHES -> stats.getCatches() == null ? null : BigDecimal.valueOf(stats.getCatches());
		};
	}

	public String label() {
		return switch (this) {
			case MATCHES -> "Matches";
			case RUNS -> "Runs";
			case BATTING_AVERAGE -> "Batting average";
			case STRIKE_RATE -> "Strike rate";
			case HUNDREDS -> "Hundreds";
			case HIGHEST_SCORE -> "Highest score";
			case WICKETS -> "Wickets";
			case BOWLING_AVERAGE -> "Bowling average";
			case ECONOMY -> "Economy";
			case CATCHES -> "Catches";
		};
	}

	public static final Map<String, OdiStat> FROM_REQUEST = Map.ofEntries(
			Map.entry("matches", MATCHES),
			Map.entry("runs", RUNS),
			Map.entry("battingAverage", BATTING_AVERAGE),
			Map.entry("batting_average", BATTING_AVERAGE),
			Map.entry("strikeRate", STRIKE_RATE),
			Map.entry("strike_rate", STRIKE_RATE),
			Map.entry("hundreds", HUNDREDS),
			Map.entry("highestScore", HIGHEST_SCORE),
			Map.entry("highest_score", HIGHEST_SCORE),
			Map.entry("wickets", WICKETS),
			Map.entry("bowlingAverage", BOWLING_AVERAGE),
			Map.entry("bowling_average", BOWLING_AVERAGE),
			Map.entry("economy", ECONOMY),
			Map.entry("catches", CATCHES));
}
