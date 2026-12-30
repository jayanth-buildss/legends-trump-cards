package com.legendstrumpcards.game.domain;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatComparatorTest {

	@Test
	void higherStatWinsForHigherIsBetterStats() {
		assertEquals(
				StatComparator.Result.LEFT,
				StatComparator.compare(OdiStat.RUNS, new BigDecimal("500"), new BigDecimal("499")));
	}

	@Test
	void lowerStatWinsForBowlingAverageAndEconomy() {
		assertEquals(
				StatComparator.Result.LEFT,
				StatComparator.compare(OdiStat.BOWLING_AVERAGE, new BigDecimal("20"), new BigDecimal("25")));
		assertEquals(
				StatComparator.Result.LEFT,
				StatComparator.compare(OdiStat.ECONOMY, new BigDecimal("4.2"), new BigDecimal("5.1")));
	}

	@Test
	void equalValueIsTie() {
		assertEquals(
				StatComparator.Result.TIE,
				StatComparator.compare(OdiStat.CATCHES, new BigDecimal("50"), new BigDecimal("50")));
	}

	@Test
	void qualifiedStatBeatsNullAndBothNullIsTie() {
		assertEquals(
				StatComparator.Result.LEFT,
				StatComparator.compare(OdiStat.BOWLING_AVERAGE, new BigDecimal("24.38"), null));
		assertEquals(
				StatComparator.Result.RIGHT,
				StatComparator.compare(OdiStat.ECONOMY, null, new BigDecimal("4.79")));
		assertEquals(
				StatComparator.Result.TIE,
				StatComparator.compare(OdiStat.BOWLING_AVERAGE, null, null));
	}

	@Test
	void highestScoreNotOutBreaksTie() {
		assertEquals(
				StatComparator.Result.LEFT,
				StatComparator.compareHighestScore(new BigDecimal("183"), true, new BigDecimal("183"), false));
		assertEquals(
				StatComparator.Result.RIGHT,
				StatComparator.compareHighestScore(new BigDecimal("183"), false, new BigDecimal("183"), true));
		assertEquals(
				StatComparator.Result.TIE,
				StatComparator.compareHighestScore(new BigDecimal("183"), true, new BigDecimal("183"), true));
	}
}
