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
}
