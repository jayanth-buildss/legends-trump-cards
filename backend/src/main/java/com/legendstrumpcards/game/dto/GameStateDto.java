package com.legendstrumpcards.game.dto;

import java.util.UUID;

public record GameStateDto(
		UUID gameId,
		String status,
		int cardsEach,
		String difficulty,
		int humanCardCount,
		int opponentCardCount,
		int tiePotCardCount,
		UUID callerPlayerId,
		UUID winnerPlayerId,
		CardDto humanTopCard,
		RoundDto lastRound) {
}
