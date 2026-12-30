package com.legendstrumpcards.room.domain;

import java.time.Instant;
import java.util.UUID;

public record RoomPlayerRow(
		UUID id,
		UUID roomId,
		String displayName,
		String role,
		boolean ready,
		String connectionStatus,
		Instant joinedAt,
		Instant lastSeenAt) {}
