package com.legendstrumpcards.game.domain;

import java.util.Set;
import java.util.UUID;

public final class GameRules {

	public static final Set<Integer> ALLOWED_CARDS_EACH = Set.of(5, 10, 15, 25, 50);
	public static final String HUMAN_PLAYER = "HUMAN";
	public static final String COMPUTER_PLAYER = "COMPUTER";

	private GameRules() {
	}

	public static void validateCardsEach(int cardsEach) {
		if (!ALLOWED_CARDS_EACH.contains(cardsEach)) {
			throw new IllegalArgumentException("cardsEach must be one of 5, 10, 15, 25, or 50");
		}
	}

	public static int tiePotCardCountAfterTie(int currentTiePotCardCount) {
		return currentTiePotCardCount + 2;
	}

	public static UUID winnerWhenOpponentHasNoCards(UUID humanId, UUID computerId, int humanCardCount, int computerCardCount) {
		if (humanCardCount == 0) {
			return computerId;
		}
		if (computerCardCount == 0) {
			return humanId;
		}
		return null;
	}
}
