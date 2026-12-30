package com.legendstrumpcards.room.dto;

import java.util.UUID;

public record RoomPlayerDto(
		UUID playerId,
		String displayName,
		String role,
		boolean ready,
		String connectionStatus,
		boolean isCaller,
		boolean currentPlayer) {}
