package com.legendstrumpcards.seed;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatRegistryTest {

	@Test
	void formulaV11ProducesCalibratedRatingsForBenchmarkLegends() {
		// Virat Kohli -> 91 LEGEND
		StatRegistry.RatingSet kohli = StatRegistry.ratings(row("virat-kohli-india", "Virat Kohli", "India",
				"BATTER", "2010S", 325, 15449, "58.74", "94.78", 57, 183, false, 5, "136.00", "6.16", 173));
		assertEquals(95, kohli.batting());
		assertEquals(18, kohli.bowling());
		assertEquals(91, kohli.fielding());
		assertEquals(99, kohli.experience());
		assertEquals(91, kohli.overall());
		assertEquals("LEGEND", StatRegistry.rarity(kohli.overall()));

		// Muttiah Muralitharan -> 90 LEGEND
		StatRegistry.RatingSet murali = StatRegistry.ratings(row("muttiah-muralitharan-sri-lanka", "Muttiah Muralitharan", "Sri Lanka",
				"BOWLER", "2000S", 350, 674, "6.80", "77.56", 0, 33, true, 534, "23.08", "3.93", 130));
		assertEquals(95, murali.bowling());
		assertEquals(90, murali.overall());
		assertEquals("LEGEND", StatRegistry.rarity(murali.overall()));

		// Shaun Pollock -> 82 EPIC
		StatRegistry.RatingSet pollock = StatRegistry.ratings(row("shaun-pollock-south-africa", "Shaun Pollock", "South Africa",
				"ALL_ROUNDER", "2000S", 303, 3519, "26.45", "86.69", 1, 130, false, 393, "24.50", "3.67", 108));
		assertEquals(82, pollock.overall());
		assertEquals("EPIC", StatRegistry.rarity(pollock.overall()));

		// Sanath Jayasuriya -> 81 EPIC (previously 71 under v1.0)
		StatRegistry.RatingSet sanath = StatRegistry.ratings(row("sanath-jayasuriya-sri-lanka", "Sanath Jayasuriya", "Sri Lanka",
				"ALL_ROUNDER", "2000S", 445, 13430, "32.36", "91.21", 28, 189, false, 323, "36.75", "4.79", 123));
		assertEquals(81, sanath.batting());
		assertEquals(71, sanath.bowling());
		assertEquals(81, sanath.overall());
		assertEquals("EPIC", StatRegistry.rarity(sanath.overall()));

		// Andrew Flintoff -> 73 RARE (previously 38 under v1.0)
		StatRegistry.RatingSet flintoff = StatRegistry.ratings(row("andrew-flintoff-england", "Andrew Flintoff", "England",
				"ALL_ROUNDER", "2000S", 141, 3394, "32.01", "88.82", 3, 123, false, 169, "24.38", "4.39", 47));
		assertEquals(73, flintoff.overall());
		assertEquals("RARE", StatRegistry.rarity(flintoff.overall()));

		// Abdul Razzaq -> 73 RARE (previously 51 under v1.0)
		StatRegistry.RatingSet razzaq = StatRegistry.ratings(row("abdul-razzaq-pakistan", "Abdul Razzaq", "Pakistan",
				"ALL_ROUNDER", "2000S", 265, 5080, "29.70", "81.25", 3, 112, false, 269, "31.83", "4.69", 35));
		assertEquals(73, razzaq.overall());
		assertEquals("RARE", StatRegistry.rarity(razzaq.overall()));

		// Jasprit Bumrah -> 70 RARE
		StatRegistry.RatingSet bumrah = StatRegistry.ratings(row("jasprit-bumrah-india", "Jasprit Bumrah", "India",
				"BOWLER", "2020S", 94, 111, "8.53", "64.16", 0, 20, true, 156, "23.93", "4.61", 19));
		assertEquals(81, bumrah.bowling());
		assertEquals(70, bumrah.overall());
		assertEquals("RARE", StatRegistry.rarity(bumrah.overall()));

		// Hardik Pandya -> 54 CLASSIC
		StatRegistry.RatingSet hardik = StatRegistry.ratings(row("hardik-pandya-india", "Hardik Pandya", "India",
				"ALL_ROUNDER", "2020S", 94, 1904, "32.82", "110.89", 0, 92, true, 91, "35.50", "5.60", 35));
		assertEquals(54, hardik.overall());
		assertEquals("CLASSIC", StatRegistry.rarity(hardik.overall()));
	}

	@Test
	void lowVolumeBowlingIsCappedAndAllSubRatingsStayInRange() {
		StatRegistry.RatingSet r = StatRegistry.ratings(row("rookie-test", "Rookie", "Test",
				"ALL_ROUNDER", "RISING_STAR", 10, 200, "25.00", "85.00", 0, 60, false, 10, "25.00", "4.50", 5));
		assertTrue(r.batting() >= 15 && r.batting() <= 38);
		assertTrue(r.bowling() >= 15 && r.bowling() <= 32);
		assertTrue(r.fielding() >= 15 && r.fielding() <= 99);
		assertTrue(r.experience() >= 15 && r.experience() <= 99);
		assertTrue(r.overall() >= 15 && r.overall() <= 99);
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
