package com.legendstrumpcards.game.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateGameRequest(
		@NotBlank String deck,
		@NotNull Integer cardsEach,
		@NotBlank String difficulty,
		String displayName) {
}
