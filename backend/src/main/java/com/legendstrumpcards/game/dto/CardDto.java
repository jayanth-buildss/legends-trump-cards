package com.legendstrumpcards.game.dto;

import java.math.BigDecimal;

public record CardDto(
		Long legendId,
		String name,
		String country,
		String role,
		String rarity,
		String era,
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
		Integer battingRating,
		Integer bowlingRating,
		Integer fieldingRating,
		Integer experienceRating,
		Integer overallRating) {
}
