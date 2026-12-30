package com.legendstrumpcards.seed.domain;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.Rarity;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatRegistryTest {

	@Test
	void formulaV11ProducesCalibratedOverallRatingsForBenchmarkLegends() {
		assertEquals(91, StatRegistry.overallRating(row("virat-kohli-india", "Virat Kohli", "India",
				"BATTER", "2010S", 325, 15449, "58.74", "94.78", 57, 183, false, 5, "136.00", "6.16", 173)));
		assertEquals(90, StatRegistry.overallRating(row("muttiah-muralitharan-sri-lanka", "Muttiah Muralitharan", "Sri Lanka",
				"BOWLER", "2000S", 350, 674, "6.80", "77.56", 0, 33, true, 534, "23.08", "3.93", 130)));
		assertEquals(82, StatRegistry.overallRating(row("shaun-pollock-south-africa", "Shaun Pollock", "South Africa",
				"ALL_ROUNDER", "2000S", 303, 3519, "26.45", "86.69", 1, 130, false, 393, "24.50", "3.67", 108)));
		assertEquals(81, StatRegistry.overallRating(row("sanath-jayasuriya-sri-lanka", "Sanath Jayasuriya", "Sri Lanka",
				"ALL_ROUNDER", "2000S", 445, 13430, "32.36", "91.21", 28, 189, false, 323, "36.75", "4.79", 123)));
		assertEquals(73, StatRegistry.overallRating(row("andrew-flintoff-england", "Andrew Flintoff", "England",
				"ALL_ROUNDER", "2000S", 141, 3394, "32.01", "88.82", 3, 123, false, 169, "24.38", "4.39", 47)));
		assertEquals(73, StatRegistry.overallRating(row("abdul-razzaq-pakistan", "Abdul Razzaq", "Pakistan",
				"ALL_ROUNDER", "2000S", 265, 5080, "29.70", "81.25", 3, 112, false, 269, "31.83", "4.69", 35)));
		assertEquals(70, StatRegistry.overallRating(row("jasprit-bumrah-india", "Jasprit Bumrah", "India",
				"BOWLER", "2020S", 94, 111, "8.53", "64.16", 0, 20, true, 156, "23.93", "4.61", 19)));
		assertEquals(54, StatRegistry.overallRating(row("hardik-pandya-india", "Hardik Pandya", "India",
				"ALL_ROUNDER", "2020S", 94, 1904, "32.82", "110.89", 0, 92, true, 91, "35.50", "5.60", 35)));
		assertEquals(80, StatRegistry.overallRating(row("mahela-jayawardene-sri-lanka", "Mahela Jayawardene", "Sri Lanka",
				"BATTER", "2010S", 448, 12650, "33.37", "78.96", 19, 144, false, 8, "70.37", "5.70", 218)));
		assertEquals(71, StatRegistry.overallRating(row("shane-watson-australia", "Shane Watson", "Australia",
				"ALL_ROUNDER", "2010S", 190, 5757, "40.54", "90.44", 9, 185, true, 168, "31.79", "4.95", 64)));
		assertEquals(64, StatRegistry.overallRating(row("shubman-gill-india", "Shubman Gill", "India",
				"BATTER", "2020S", 76, 3976, "64.12", "102.87", 12, 223, true, 0, null, null, 42)));
	}

	@Test
	void overallRatingStaysInRange() {
		int rookie = StatRegistry.overallRating(row("rookie-test", "Rookie", "Test",
				"ALL_ROUNDER", "RISING_STAR", 10, 200, "25.00", "85.00", 0, 60, false, 10, "25.00", "4.50", 5));
		assertTrue(rookie >= 15 && rookie <= 99);
	}

	@Test
	void rarityThresholdsMatchSpec() {
		assertEquals("LEGEND", StatRegistry.rarity(85));
		assertEquals("EPIC", StatRegistry.rarity(78));
		assertEquals("RARE", StatRegistry.rarity(70));
		assertEquals("CLASSIC", StatRegistry.rarity(69));
	}

	private static SeedRow row(String id, String name, String country, String role, String era,
			int matches, int runs, String batAvg, String sr, int hundreds, int hs, boolean notOut,
			int wickets, String bowlAvg, String econ, Integer catches) {
		return new SeedRow(id, name, country, role, era, matches, runs,
				new BigDecimal(batAvg), new BigDecimal(sr), hundreds, hs, notOut, wickets,
				bowlAvg == null ? null : new BigDecimal(bowlAvg),
				econ == null ? null : new BigDecimal(econ),
				catches, "https://example.test/" + id, LocalDate.of(2026, 12, 30), false);
	}
}
