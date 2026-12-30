package com.legendstrumpcards.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public final class StatRegistry {
	public static final String FORMULA_VERSION = "1.0";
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

	public static RatingSet ratings(SeedRow r) {
		int batting = 0;
		if (r.matches() >= 25 && r.runs() >= 1000) {
			batting = clamp(Math.round(40f * clamp01(r.runs() / 18000f)
					+ 25f * clamp01(r.battingAverage().floatValue() / 60f)
					+ 20f * clamp01(r.strikeRate().floatValue() / 110f)
					+ 15f * clamp01(r.hundreds() / 50f)));
		}

		int bowling = 0;
		if (r.matches() >= 25 && r.wickets() >= 50 && r.bowlingAverage() != null && r.economy() != null) {
			bowling = clamp(Math.round(55f * clamp01(r.wickets() / 300f)
					+ 25f * (1f - clamp01(r.bowlingAverage().floatValue() / 50f))
					+ 20f * (1f - clamp01(r.economy().floatValue() / 7f))));
		}

		int fielding = clamp(Math.round(r.matches() < 25 || r.catches() == null ? 0 :
				30f * clamp01(r.matches() / 350f) + 70f * clamp01(r.catches().floatValue() / 400f)));
		int experience = clamp(Math.round(100f * clamp01(r.matches() / 350f)));
		int overall = clamp(Math.round(batting * 0.35f + bowling * 0.25f
				+ fielding * 0.20f + experience * 0.20f));
		return new RatingSet(batting, bowling, fielding, experience, overall);
	}

	public static String rarity(int overall) {
		if (overall >= LEGEND_THRESHOLD) return "LEGEND";
		if (overall >= EPIC_THRESHOLD) return "EPIC";
		if (overall >= RARE_THRESHOLD) return "RARE";
		return "CLASSIC";
	}

	private static float clamp01(float value) { return Math.max(0f, Math.min(1f, value)); }
	private static int clamp(int value) { return Math.max(0, Math.min(100, value)); }

	public record RatingSet(int batting, int bowling, int fielding, int experience, int overall) {}

	public static BigDecimal decimal(String value) {
		return value == null || value.isBlank() ? null : new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
	}
}
