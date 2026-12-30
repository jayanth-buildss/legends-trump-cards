package com.legendstrumpcards.game.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.legendstrumpcards.game.dto.CreateGameRequest;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;

@Service
public class GameService {

	private final GameCreationService creationService;
	private final GameQueryService queryService;
	private final RoundResolutionService roundResolutionService;

	public GameService(
			GameCreationService creationService,
			GameQueryService queryService,
			RoundResolutionService roundResolutionService) {
		this.creationService = creationService;
		this.queryService = queryService;
		this.roundResolutionService = roundResolutionService;
	}

	public GameStateDto createComputerGame(CreateGameRequest request) {
		return creationService.createComputerGame(request);
	}

	public GameStateDto getGame(UUID gameId) {
		return queryService.getGame(gameId);
	}

	public RoundPickResponseDto pick(UUID gameId, int roundNumber, String idempotencyKey, String requestedStat) {
		return roundResolutionService.pick(gameId, roundNumber, idempotencyKey, requestedStat);
	}

	public RoundPickResponseDto computerTurn(UUID gameId, int roundNumber, String idempotencyKey) {
		return roundResolutionService.computerTurn(gameId, roundNumber, idempotencyKey);
	}
}
