package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;

public final class StatComparator {

	private StatComparator() {
	}

	public enum Result {
		LEFT,
		RIGHT,
		TIE
	}

	public static Result compare(OdiStat stat, BigDecimal left, BigDecimal right) {
		return OdiStat.compare(stat, left, right);
	}

	/**
	 * Compares highest scores with cricket not-out tie-breaking: 183* beats 183.
	 */
	public static Result compareHighestScore(
			BigDecimal left, boolean leftNotOut,
			BigDecimal right, boolean rightNotOut) {
		Result base = OdiStat.compare(OdiStat.HIGHEST_SCORE, left, right);
		if (base != Result.TIE || left == null || right == null) {
			return base;
		}
		if (leftNotOut == rightNotOut) {
			return Result.TIE;
		}
		return leftNotOut ? Result.LEFT : Result.RIGHT;
	}
}
