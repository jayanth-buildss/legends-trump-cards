package com.legendstrumpcards.seed.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SeedRow(
	String externalId, String name, String country, String role, String era,
	int matches, int runs, BigDecimal battingAverage, BigDecimal strikeRate,
	int hundreds, int highestScore, boolean highestScoreNotOut, int wickets,
	BigDecimal bowlingAverage, BigDecimal economy, Integer catches,
	String sourceUrl, LocalDate statsAsOf, boolean csvVerified) {}
