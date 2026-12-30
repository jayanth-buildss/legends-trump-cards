package com.legendstrumpcards.room.domain;

import java.time.Instant;
import java.util.UUID;

public record RoomRow(
		UUID id,
		String roomCode,
		UUID hostPlayerId,
		int cardsEach,
		String deckCode,
		String status,
		UUID gameId,
		String difficulty,
		Instant createdAt,
		Instant updatedAt,
		Instant expiresAt) {}
