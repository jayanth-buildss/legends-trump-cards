package com.legendstrumpcards.game.domain;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameRulesTest {

	@Test
	void acceptsOnlyConfiguredCardsEachValues() {
		List.of(5, 10, 15, 25, 50).forEach(
				cardsEach -> assertDoesNotThrow(() -> GameRules.validateCardsEach(cardsEach)));
		assertThrows(IllegalArgumentException.class, () -> GameRules.validateCardsEach(7));
		assertTrue(GameRules.ALLOWED_CARDS_EACH.contains(10));
	}

	@Test
	void tieAddsTwoCardsToTiePot() {
		assertEquals(4, GameRules.tiePotCardCountAfterTie(2));
	}

	@Test
	void winConditionUsesZeroOpponentCards() {
		UUID human = UUID.randomUUID();
		UUID computer = UUID.randomUUID();
		assertEquals(computer, GameRules.winnerWhenOpponentHasNoCards(human, computer, 0, 3));
		assertEquals(human, GameRules.winnerWhenOpponentHasNoCards(human, computer, 3, 0));
		assertNull(GameRules.winnerWhenOpponentHasNoCards(human, computer, 3, 3));
	}
}
