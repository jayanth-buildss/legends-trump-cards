package com.legendstrumpcards.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public final class StatRegistry {
	public static final String FORMULA_VERSION = "1.1";
	public static final int LEGEND_THRESHOLD = 85;
	public static final int EPIC_THRESHOLD = 78;
	public static final int RARE_THRESHOLD = 70;

	private static final Map<String, Boolean> LOWER_IS_BETTER = Map.of(
			"bowling_average", true,
			"economy", true,
			"batting_average", false,
			"strike_rate", false,
			"runs", false,
			"wickets", false,
			"catches", false,
			"matches", false);

	private StatRegistry() {}

	public static boolean isLowerIsBetter(String stat) {
		return Boolean.TRUE.equals(LOWER_IS_BETTER.get(stat));
	}

	/**
	 * Calibrated Rating Formula v1.1:
	 * - Smooth sqrt volume scaling with realistic ODI career anchors.
	 * - Sub-ratings clamped 15-99 (unqualified/low-volume bowling capped 15-32).
	 * - Role-aware overall weighting with best-discipline + synergy for ALL_ROUNDER.
	 */
	public static RatingSet ratings(SeedRow r) {
		int matches = r.matches();
		int runs = r.runs();
		int wickets = r.wickets();

		int batting;
		if (matches < 15 || runs < 300 || r.battingAverage() == null || r.strikeRate() == null) {
			batting = clamp(Math.round(15f + Math.min(23f, runs / 20f)), 15, 38);
		} else {
			double vol = Math.sqrt(clamp01(matches / 220.0));
			double quality = 0.36 * Math.sqrt(clamp01(runs / 13000.0))
					+ 0.30 * clamp01((r.battingAverage().doubleValue() - 10.0) / 42.0)
					+ 0.19 * clamp01((r.strikeRate().doubleValue() - 62.0) / 43.0)
					+ 0.15 * Math.sqrt(clamp01(r.hundreds() / 32.0));
			batting = clamp(Math.round((float) (15.0 + 84.0 * (0.22 * vol + 0.78) * quality)), 15, 99);
		}

		int bowling;
		if (wickets < 25 || r.bowlingAverage() == null || r.economy() == null) {
			bowling = clamp(Math.round(15f + Math.min(17f, wickets * 0.65f)), 15, 32);
		} else {
			double vol = Math.sqrt(clamp01(matches / 110.0));
			double quality = 0.42 * Math.sqrt(clamp01(wickets / 240.0))
					+ 0.34 * clamp01((44.0 - r.bowlingAverage().doubleValue()) / 23.0)
					+ 0.24 * clamp01((6.2 - r.economy().doubleValue()) / 2.4);
			bowling = clamp(Math.round((float) (15.0 + 84.0 * (0.16 * vol + 0.84) * quality)), 15, 99);
		}

		double catchesVal = r.catches() == null ? 0.0 : r.catches();
		int fielding = clamp(Math.round((float) (15.0 + 82.0
				* (0.66 * Math.sqrt(clamp01(catchesVal / 220.0))
						+ 0.34 * Math.sqrt(clamp01(matches / 240.0))))), 15, 97);

		int experience = clamp(Math.round((float) (15.0 + 84.0 * Math.sqrt(clamp01(matches / 320.0)))), 15, 99);

		double rawOverall = switch (r.role().toUpperCase()) {
			case "BATTER" -> 0.60 * batting + 0.15 * fielding + 0.19 * experience + 0.06 * bowling;
			case "BOWLER" -> 0.64 * bowling + 0.13 * fielding + 0.17 * experience + 0.06 * batting;
			case "WICKETKEEPER_BATTER" -> 0.52 * batting + 0.28 * fielding + 0.20 * experience;
			default -> 0.50 * Math.max(batting, bowling) + 0.28 * Math.min(batting, bowling)
					+ 0.07 * fielding + 0.15 * experience;
		};
		int overall = clamp(Math.round((float) rawOverall), 15, 99);
		return new RatingSet(batting, bowling, fielding, experience, overall);
	}

	public static String rarity(int overall) {
		if (overall >= LEGEND_THRESHOLD) return "LEGEND";
		if (overall >= EPIC_THRESHOLD) return "EPIC";
		if (overall >= RARE_THRESHOLD) return "RARE";
		return "CLASSIC";
	}

	private static double clamp01(double value) {
		return Math.max(0.0, Math.min(1.0, value));
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	public record RatingSet(int batting, int bowling, int fielding, int experience, int overall) {}

	public static BigDecimal decimal(String value) {
		return value == null || value.isBlank() ? null : new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
	}
}
