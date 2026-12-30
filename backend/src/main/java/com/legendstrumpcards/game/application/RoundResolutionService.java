package com.legendstrumpcards.game.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
public class RoundResolutionService {

	private final GameRepository gameRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final GameQueryService queryService;

	public RoundResolutionService(
			GameRepository gameRepository,
			GameCardRepository cardRepository,
			GameRoundRepository roundRepository,
			GameQueryService queryService) {
		this.gameRepository = gameRepository;
		this.cardRepository = cardRepository;
		this.roundRepository = roundRepository;
		this.queryService = queryService;
	}

	@Transactional
	public RoundPickResponseDto pick(UUID gameId, int roundNumber, String idempotencyKey, String requestedStat) {
		GameRow game = gameRepository.lockById(gameId);

		RoundDto existingByNumber = roundRepository.findByNumber(gameId, roundNumber);
		if (existingByNumber != null) {
			return new RoundPickResponseDto(queryService.getGame(gameId), existingByNumber);
		}
		RoundDto existingByKey = roundRepository.findByIdempotencyKey(gameId, idempotencyKey);
		if (existingByKey != null) {
			return new RoundPickResponseDto(queryService.getGame(gameId), existingByKey);
		}
		if (!"PLAYING".equals(game.status())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Game is already completed");
		}
		if (roundNumber != game.roundCount() + 1) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Expected round " + (game.roundCount() + 1) + ", received " + roundNumber);
		}

		UUID humanId = gameRepository.findPlayerId(gameId, "HUMAN");
		UUID computerId = gameRepository.findPlayerId(gameId, "COMPUTER");
		UUID callerId = game.callerPlayerId();
		CardDto callerTop = callerId.equals(humanId)
				? cardRepository.findTopCard(gameId, humanId)
				: cardRepository.findTopCard(gameId, computerId);
		CardDto opponentTop = callerId.equals(humanId)
				? cardRepository.findTopCard(gameId, computerId)
				: cardRepository.findTopCard(gameId, humanId);
		if (callerTop == null || opponentTop == null) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "No active top cards remain");
		}

		OdiStat stat = callerId.equals(humanId)
				? parseRequestedStat(requestedStat)
				: selectComputerStat(game.difficulty(), callerTop, game.gameSeed(), roundNumber);
		BigDecimal callerValue = statValue(stat, callerTop);
		BigDecimal opponentValue = statValue(stat, opponentTop);
		StatComparator.Result comparison = StatComparator.compare(stat, callerValue, opponentValue);

		Long callerCardId = cardRepository.findTopCardId(
				gameId,
				callerId.equals(humanId) ? humanId : computerId);
		UUID opponentPlayerId = callerId.equals(humanId) ? computerId : humanId;
		Long opponentCardId = cardRepository.findTopCardId(gameId, opponentPlayerId);
		UUID winnerId = comparison == StatComparator.Result.TIE
				? null
				: comparison == StatComparator.Result.LEFT ? callerId : opponentPlayerId;
		int cardsTransferred = resolveCards(game, gameId, callerCardId, opponentCardId, winnerId);

		roundRepository.insert(
				gameId,
				roundNumber,
				callerId,
				stat.name(),
				callerCardId,
				opponentCardId,
				callerValue,
				opponentValue,
				winnerId,
				comparison == StatComparator.Result.TIE,
				cardsTransferred,
				idempotencyKey);
		gameRepository.incrementRoundCount(gameId);
		if (winnerId != null) {
			gameRepository.updateTurn(gameId, winnerId);
		}

		int humanCount = cardRepository.countActive(gameId, humanId);
		int computerCount = cardRepository.countActive(gameId, computerId);
		gameRepository.updatePlayerCardCount(humanId, humanCount);
		gameRepository.updatePlayerCardCount(computerId, computerCount);
		UUID finalWinner = GameRules.winnerWhenOpponentHasNoCards(
				humanId,
				computerId,
				humanCount,
				computerCount);
		if (finalWinner != null) {
			gameRepository.complete(gameId, finalWinner);
		}

		RoundDto round = roundRepository.findLast(gameId);
		return new RoundPickResponseDto(queryService.getGame(gameId), round);
	}

	private int resolveCards(
			GameRow game,
			UUID gameId,
			Long callerCardId,
			Long opponentCardId,
			UUID winnerId) {
		if (winnerId == null) {
			cardRepository.moveToTiePot(callerCardId, opponentCardId);
			int newPot = GameRules.tiePotCardCountAfterTie(game.tiePotCardCount());
			gameRepository.updateTiePot(gameId, newPot);
			return 2;
		}

		Integer maxPosition = cardRepository.maxPosition(gameId, winnerId);
		List<Long> cardIds = new ArrayList<>();
		cardIds.add(callerCardId);
		cardIds.add(opponentCardId);
		cardIds.addAll(cardRepository.findTiePotCardIds(gameId));
		int position = maxPosition + 1;
		for (Long cardId : cardIds) {
			cardRepository.transferToPlayer(cardId, winnerId, position++);
		}
		gameRepository.updateTiePot(gameId, 0);
		return cardIds.size();
	}

	private OdiStat parseRequestedStat(String requestedStat) {
		OdiStat stat = OdiStat.FROM_REQUEST.get(requestedStat);
		if (stat == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown stat: " + requestedStat);
		}
		return stat;
	}

	private OdiStat selectComputerStat(
			String difficulty,
			CardDto card,
			long seed,
			int roundNumber) {
		List<OdiStat> stats = List.of(
				OdiStat.MATCHES,
				OdiStat.RUNS,
				OdiStat.BATTING_AVERAGE,
				OdiStat.STRIKE_RATE,
				OdiStat.HUNDREDS,
				OdiStat.HIGHEST_SCORE,
				OdiStat.WICKETS,
				OdiStat.BOWLING_AVERAGE,
				OdiStat.ECONOMY,
				OdiStat.CATCHES);
		List<OdiStat> usable = stats.stream()
				.filter(stat -> statValue(stat, card) != null)
				.toList();
		if (usable.isEmpty()) {
			return OdiStat.RUNS;
		}
		Random random = new Random(seed ^ roundNumber);
		if ("EASY".equals(difficulty)) {
			return usable.get(random.nextInt(usable.size()));
		}
		OdiStat strongest = usable.get(0);
		Integer strongestRating = ratingFor(strongest, card);
		for (OdiStat stat : usable) {
			Integer rating = ratingFor(stat, card);
			if (rating != null && (strongestRating == null || rating > strongestRating)) {
				strongest = stat;
				strongestRating = rating;
			}
		}
		if ("MEDIUM".equals(difficulty) && random.nextInt(100) >= 75) {
			return usable.get(random.nextInt(usable.size()));
		}
		return strongest;
	}

	private Integer ratingFor(OdiStat stat, CardDto card) {
		return switch (stat) {
			case MATCHES, HIGHEST_SCORE, HUNDREDS, RUNS,
					BATTING_AVERAGE, STRIKE_RATE -> card.battingRating();
			case WICKETS, BOWLING_AVERAGE, ECONOMY -> card.bowlingRating();
			case CATCHES -> card.fieldingRating();
		};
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
