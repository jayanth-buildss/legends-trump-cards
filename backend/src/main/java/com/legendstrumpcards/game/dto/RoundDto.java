package com.legendstrumpcards.game.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RoundDto(
		int roundNumber,
		String pickedStat,
		BigDecimal humanValue,
		BigDecimal opponentValue,
		CardDto humanCard,
		CardDto opponentCard,
		UUID winnerPlayerId,
		Boolean winnerIsHuman,
		boolean tie,
		int cardsTransferred) {
}
