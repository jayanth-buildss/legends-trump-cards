package com.legendstrumpcards.game.application;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.GameRules;
import com.legendstrumpcards.game.dto.CreateGameRequest;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;

@Service
public class GameCreationService {

	private final GameRepository gameRepository;
	private final GameCardRepository cardRepository;
	private final GameQueryService queryService;

	public GameCreationService(
			GameRepository gameRepository,
			GameCardRepository cardRepository,
			GameQueryService queryService) {
		this.gameRepository = gameRepository;
		this.cardRepository = cardRepository;
		this.queryService = queryService;
	}

	@Transactional
	public GameStateDto createComputerGame(CreateGameRequest request) {
		GameRules.validateCardsEach(request.cardsEach());
		String difficulty = normalizeDifficulty(request.difficulty());
		if (!List.of("EASY", "MEDIUM", "HARD").contains(difficulty)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "difficulty must be EASY, MEDIUM, or HARD");
		}

		Long deckId = gameRepository.findActiveDeckId(request.deck());
		if (deckId == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Deck not found: " + request.deck());
		}

		List<Long> legendIds = gameRepository.findEligibleLegendIds(deckId);
		int required = request.cardsEach() * 2;
		if (legendIds.size() < required) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Deck has " + legendIds.size() + " eligible legends; " + required + " are required");
		}

		long seed = new SecureRandom().nextLong();
		Collections.shuffle(legendIds, new Random(seed));
		List<Long> selected = legendIds.subList(0, required);

		UUID gameId = UUID.randomUUID();
		UUID humanId = UUID.randomUUID();
		UUID computerId = UUID.randomUUID();
		UUID callerId = new Random(seed).nextBoolean() ? humanId : computerId;

		gameRepository.insertGame(gameId, difficulty, request.cardsEach(), deckId, seed);
		gameRepository.insertPlayer(
				humanId,
				gameId,
				displayName(request.displayName()),
				"HUMAN",
				1,
				request.cardsEach());
		gameRepository.insertPlayer(
				computerId,
				gameId,
				"Computer",
				"COMPUTER",
				2,
				request.cardsEach());
		gameRepository.setCurrentTurn(gameId, callerId);

		for (int i = 0; i < request.cardsEach(); i++) {
			cardRepository.insert(gameId, humanId, selected.get(i), i);
			cardRepository.insert(gameId, computerId, selected.get(request.cardsEach() + i), i);
		}
		return queryService.getGame(gameId);
	}

	private String normalizeDifficulty(String difficulty) {
		return difficulty == null ? "" : difficulty.trim().toUpperCase();
	}

	private String displayName(String displayName) {
		return displayName == null || displayName.isBlank() ? "Player" : displayName.trim();
	}
}
