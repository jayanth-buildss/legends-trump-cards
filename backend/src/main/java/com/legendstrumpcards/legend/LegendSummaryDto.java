package com.legendstrumpcards.legend;

import java.time.LocalDate;

public record LegendSummaryDto(
		Long id,
		String name,
		String country,
		String role,
		LegendEra era,
		Rarity rarity,
		String imageUrl,
		LocalDate statsAsOf) {

	public static LegendSummaryDto from(Legend legend) {
		return new LegendSummaryDto(
				legend.getId(),
				legend.getName(),
				legend.getCountry(),
				legend.getRole(),
				legend.getEra(),
				legend.getRarity(),
				legend.getImageUrl(),
				legend.getStatsAsOf());
	}
}
