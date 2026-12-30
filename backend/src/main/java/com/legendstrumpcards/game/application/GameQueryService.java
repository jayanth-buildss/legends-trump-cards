package com.legendstrumpcards.game.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRow;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;

@Service
public class GameQueryService {

	private final GameRepository gameRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;

	public GameQueryService(
			GameRepository gameRepository,
			GameCardRepository cardRepository,
			GameRoundRepository roundRepository) {
		this.gameRepository = gameRepository;
		this.cardRepository = cardRepository;
		this.roundRepository = roundRepository;
	}

	@Transactional(readOnly = true)
	public GameStateDto getGame(UUID gameId) {
		UUID humanId = gameRepository.findPlayerId(gameId, "HUMAN");
		return getGameForPlayer(gameId, humanId);
	}

	@Transactional(readOnly = true)
	public GameStateDto getGameForPlayer(UUID gameId, UUID viewerPlayerId) {
		GameRow game = gameRepository.findById(gameId);
		UUID humanId = viewerPlayerId;
		UUID opponentId = findOpponentId(gameId, viewerPlayerId);
		CardDto humanTop = cardRepository.findTopCard(gameId, humanId);
		RoundDto lastRound = roundRepository.findLast(gameId);
		return new GameStateDto(
				game.gameId(),
				game.status(),
				game.cardsEach(),
				game.difficulty(),
				cardRepository.countActive(gameId, humanId),
				cardRepository.countActive(gameId, opponentId),
				game.tiePotCardCount(),
				game.callerPlayerId(),
				game.winnerPlayerId(),
				humanTop,
				lastRound);
	}

	private UUID findOpponentId(UUID gameId, UUID viewerPlayerId) {
		UUID humanId = gameRepository.findPlayerId(gameId, "HUMAN");
		try {
			UUID computerId = gameRepository.findPlayerId(gameId, "COMPUTER");
			return viewerPlayerId.equals(humanId) ? computerId : humanId;
		} catch (org.springframework.dao.EmptyResultDataAccessException exception) {
			UUID guestId = gameRepository.findPlayerId(gameId, "GUEST");
			return viewerPlayerId.equals(humanId) ? guestId : humanId;
		}
	}
}
