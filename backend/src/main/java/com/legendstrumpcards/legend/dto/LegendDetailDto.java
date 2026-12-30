package com.legendstrumpcards.legend.dto;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendEra;
import com.legendstrumpcards.legend.domain.LegendStats;
import com.legendstrumpcards.legend.domain.Rarity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LegendDetailDto(
		Long id,
		String name,
		String country,
		String role,
		LegendEra era,
		Rarity rarity,
		String imageUrl,
		String sourceUrl,
		LocalDate statsAsOf,
		boolean verified,
		StatsDto stats) {

	public record StatsDto(
			Integer matches,
			Integer runs,
			BigDecimal battingAverage,
			BigDecimal strikeRate,
			Integer hundreds,
			Integer highestScore,
			Boolean highestScoreNotOut,
			Integer wickets,
			BigDecimal bowlingAverage,
			BigDecimal economy,
			Integer catches,
			Integer overallRating) {

		public static StatsDto from(LegendStats stats) {
			return new StatsDto(
					stats.getMatches(),
					stats.getRuns(),
					stats.getBattingAverage(),
					stats.getStrikeRate(),
					stats.getHundreds(),
					stats.getHighestScore(),
					stats.isHighestScoreNotOut(),
					stats.getWickets(),
					stats.getBowlingAverage(),
					stats.getEconomy(),
					stats.getCatches(),
					stats.getOverallRating());
		}
	}

	public static LegendDetailDto from(Legend legend) {
		LegendStats stats = legend.getStats();
		return new LegendDetailDto(
				legend.getId(),
				legend.getName(),
				legend.getCountry(),
				legend.getRole(),
				legend.getEra(),
				legend.getRarity(),
				legend.getImageUrl(),
				legend.getSourceUrl(),
				legend.getStatsAsOf(),
				legend.isVerified(),
				stats == null ? null : StatsDto.from(stats));
	}
}
