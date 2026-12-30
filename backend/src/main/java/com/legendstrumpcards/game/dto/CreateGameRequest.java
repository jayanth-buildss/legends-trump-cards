package com.legendstrumpcards.game.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateGameRequest(
		String deck,
		@NotNull Integer cardsEach,
		@NotBlank String difficulty,
		String displayName) {

	public CreateGameRequest(Integer cardsEach, String difficulty, String displayName) {
		this("LEGENDS", cardsEach, difficulty, displayName);
	}
}
