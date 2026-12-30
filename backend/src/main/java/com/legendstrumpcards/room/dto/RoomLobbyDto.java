package com.legendstrumpcards.room.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundDto;

public record RoomLobbyDto(
		String roomCode,
		String status,
		UUID gameId,
		int cardsEach,
		String deckCode,
		String difficulty,
		List<RoomPlayerDto> players,
		String viewerRole,
		UUID currentTurnPlayerId,
		boolean currentTurnIsViewer,
		int callerCardCount,
		int opponentCardCount,
		int tiePotCardCount,
		CardDto callerTopCard,
		RoundDto lastRound,
		Instant updatedAt,
		String closedReason,
		String closedByRole) {}
