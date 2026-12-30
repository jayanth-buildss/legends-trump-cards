package com.legendstrumpcards.game.infrastructure;

import java.util.UUID;

public record GameRow(
		UUID gameId,
		String status,
		int cardsEach,
		String difficulty,
		long gameSeed,
		UUID callerPlayerId,
		int tiePotCardCount,
		int roundCount,
		UUID winnerPlayerId) {
}
