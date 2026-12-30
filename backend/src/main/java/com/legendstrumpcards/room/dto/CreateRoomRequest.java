package com.legendstrumpcards.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoomRequest(
		@NotBlank @Size(max = 80) String hostDisplayName,
		Integer cardsEach,
		@Size(max = 50) String deckCode) {}
