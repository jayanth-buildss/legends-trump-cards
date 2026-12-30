package com.legendstrumpcards.room.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.application.GameQueryService;
import com.legendstrumpcards.game.domain.GameRules;
import com.legendstrumpcards.game.domain.OdiStat;
import com.legendstrumpcards.game.domain.StatComparator;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRow;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;

@Service
public class RoomRoundService {
	private final GameRepository gameRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final GameQueryService gameQueryService;

	public RoomRoundService(GameRepository gameRepository, GameCardRepository cardRepository,
			GameRoundRepository roundRepository, GameQueryService gameQueryService) {
		this.gameRepository = gameRepository;
		this.cardRepository = cardRepository;
		this.roundRepository = roundRepository;
		this.gameQueryService = gameQueryService;
	}

	@Transactional
	public RoundPickResponseDto pick(UUID gameId, int roundNumber, UUID callerId,
			String idempotencyKey, String requestedStat) {
		if (idempotencyKey == null || idempotencyKey.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key is required");
		}
		if (!idempotencyKey.matches("[A-Za-z0-9._~-]{1,128}")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Idempotency-Key");
		}
		GameRow game = gameRepository.lockById(gameId);
		RoundDto existing = roundRepository.findByIdempotencyKey(gameId, idempotencyKey);
		if (existing == null) existing = roundRepository.findByNumber(gameId, roundNumber);
		if (existing != null) {
			return new RoundPickResponseDto(gameQueryService.getGameForPlayer(gameId, callerId), existing);
		}
		if (!"PLAYING".equals(game.status())) throw new ResponseStatusException(
				HttpStatus.CONFLICT, "Game is already completed");
		if (roundNumber != game.roundCount() + 1) throw new ResponseStatusException(
				HttpStatus.CONFLICT, "Expected round " + (game.roundCount() + 1) + ", received " + roundNumber);
		if (!callerId.equals(game.callerPlayerId())) throw new ResponseStatusException(
				HttpStatus.CONFLICT, "It is not your turn");

		UUID humanId = gameRepository.findPlayerId(gameId, "HUMAN");
		UUID opponentId;
		try {
			opponentId = gameRepository.findPlayerId(gameId, "GUEST");
		} catch (org.springframework.dao.EmptyResultDataAccessException exception) {
			opponentId = gameRepository.findPlayerId(gameId, "COMPUTER");
		}
		CardDto callerTop = cardRepository.findTopCard(gameId, callerId);
		CardDto opponentTop = cardRepository.findTopCard(gameId, opponentId.equals(callerId) ? humanId : opponentId);
		if (callerTop == null || opponentTop == null) throw new ResponseStatusException(
				HttpStatus.CONFLICT, "No active top cards remain");

		OdiStat stat = OdiStat.FROM_REQUEST.get(requestedStat);
		if (stat == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
				"Unknown stat: " + requestedStat);
		BigDecimal callerValue = statValue(stat, callerTop);
		BigDecimal opponentValue = statValue(stat, opponentTop);
		if (callerValue == null || opponentValue == null) throw new ResponseStatusException(
				HttpStatus.CONFLICT, "Selected stat is unavailable");
		StatComparator.Result comparison = StatComparator.compare(stat, callerValue, opponentValue);

		Long callerCardId = cardRepository.findTopCardId(gameId, callerId);
		Long opponentCardId = cardRepository.findTopCardId(gameId, opponentId.equals(callerId) ? humanId : opponentId);
		UUID winnerId = comparison == StatComparator.Result.TIE ? null
				: comparison == StatComparator.Result.LEFT ? callerId
				: (opponentId.equals(callerId) ? humanId : opponentId);
		int transferred = resolveCards(game, gameId, callerCardId, opponentCardId, winnerId);
		roundRepository.insert(gameId, roundNumber, callerId, stat.name(), callerCardId,
				opponentCardId, callerValue, opponentValue, winnerId,
				comparison == StatComparator.Result.TIE, transferred, idempotencyKey);
		gameRepository.incrementRoundCount(gameId);
		if (winnerId != null) gameRepository.updateTurn(gameId, winnerId);

		int humanCount = cardRepository.countActive(gameId, humanId);
		int guestCount = cardRepository.countActive(gameId, opponentId);
		gameRepository.updatePlayerCardCount(humanId, humanCount);
		gameRepository.updatePlayerCardCount(opponentId, guestCount);
		UUID finalWinner = GameRules.winnerWhenOpponentHasNoCards(humanId, opponentId, humanCount, guestCount);
		if (finalWinner != null) gameRepository.complete(gameId, finalWinner);

		RoundDto round = roundRepository.findLast(gameId);
		return new RoundPickResponseDto(gameQueryService.getGameForPlayer(gameId, callerId), round);
	}

	private int resolveCards(GameRow game, UUID gameId, Long callerCardId,
			Long opponentCardId, UUID winnerId) {
		if (winnerId == null) {
			cardRepository.moveToTiePot(callerCardId, opponentCardId);
			gameRepository.updateTiePot(gameId, GameRules.tiePotCardCountAfterTie(game.tiePotCardCount()));
			return 2;
		}
		Integer maxPosition = cardRepository.maxPosition(gameId, winnerId);
		List<Long> ids = new ArrayList<>();
		ids.add(callerCardId);
		ids.add(opponentCardId);
		ids.addAll(cardRepository.findTiePotCardIds(gameId));
		int position = maxPosition + 1;
		for (Long id : ids) cardRepository.transferToPlayer(id, winnerId, position++);
		gameRepository.updateTiePot(gameId, 0);
		return ids.size();
	}

	private BigDecimal statValue(OdiStat stat, CardDto card) {
		return switch (stat) {
			case MATCHES -> card.matches() == null ? null : BigDecimal.valueOf(card.matches());
			case RUNS -> card.runs() == null ? null : BigDecimal.valueOf(card.runs());
			case BATTING_AVERAGE -> card.battingAverage();
			case STRIKE_RATE -> card.strikeRate();
			case HUNDREDS -> card.hundreds() == null ? null : BigDecimal.valueOf(card.hundreds());
			case HIGHEST_SCORE -> card.highestScore() == null ? null : BigDecimal.valueOf(card.highestScore());
			case WICKETS -> card.wickets() == null ? null : BigDecimal.valueOf(card.wickets());
			case BOWLING_AVERAGE -> card.bowlingAverage();
			case ECONOMY -> card.economy();
			case CATCHES -> card.catches() == null ? null : BigDecimal.valueOf(card.catches());
		};
	}
}
