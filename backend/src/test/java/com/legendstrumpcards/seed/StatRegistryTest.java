package com.legendstrumpcards.seed;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatRegistryTest {

	@Test
	void formulaV1ProducesExpectedRatingsForSanathAndFlintoff() {
		SeedRow sanath = new SeedRow(
				"sanath-jayasuriya-sri-lanka", "Sanath Jayasuriya", "Sri Lanka", "ALL_ROUNDER", "2000S",
				445, 13430, new BigDecimal("32.36"), new BigDecimal("91.21"), 28, 189, false,
				323, new BigDecimal("36.75"), new BigDecimal("4.79"), 123,
				"https://example.test/sanath", LocalDate.of(2026, 12, 30), false);
		StatRegistry.RatingSet sanathRatings = StatRegistry.ratings(sanath);
		assertEquals(68, sanathRatings.batting());
		assertEquals(68, sanathRatings.bowling());
		assertEquals(52, sanathRatings.fielding());
		assertEquals(100, sanathRatings.experience());
		assertEquals(71, sanathRatings.overall());
		assertEquals("RARE", StatRegistry.rarity(sanathRatings.overall()));

		SeedRow flintoff = new SeedRow(
				"andrew-flintoff-england", "Andrew Flintoff", "England", "ALL_ROUNDER", "2000S",
				141, 3394, new BigDecimal("32.01"), new BigDecimal("88.82"), 3, 123, false,
				169, new BigDecimal("24.38"), new BigDecimal("4.39"), 47,
				"https://example.test/flintoff", LocalDate.of(2026, 12, 30), false);
		StatRegistry.RatingSet flintoffRatings = StatRegistry.ratings(flintoff);
		assertEquals(38, flintoffRatings.batting());
		assertEquals(51, flintoffRatings.bowling());
		assertEquals(20, flintoffRatings.fielding());
		assertEquals(40, flintoffRatings.experience());
		assertEquals(38, flintoffRatings.overall());
		assertEquals("CLASSIC", StatRegistry.rarity(flintoffRatings.overall()));
	}

	@Test
	void volumeGatesZeroOutUnqualifiedComponents() {
		SeedRow rookie = new SeedRow(
				"rookie-test", "Rookie", "Test", "ALL_ROUNDER", "RISING_STAR",
				10, 400, new BigDecimal("40.00"), new BigDecimal("95.00"), 1, 80, false,
				10, new BigDecimal("25.00"), new BigDecimal("4.50"), 5,
				"https://example.test/rookie", LocalDate.of(2026, 12, 30), false);
		StatRegistry.RatingSet r = StatRegistry.ratings(rookie);
		assertEquals(0, r.batting());
		assertEquals(0, r.bowling());
		assertEquals(0, r.fielding());
	}

	@Test
	void rarityThresholdsMatchSpec() {
		assertEquals("LEGEND", StatRegistry.rarity(85));
		assertEquals("EPIC", StatRegistry.rarity(78));
		assertEquals("RARE", StatRegistry.rarity(70));
		assertEquals("CLASSIC", StatRegistry.rarity(69));
	}
}
