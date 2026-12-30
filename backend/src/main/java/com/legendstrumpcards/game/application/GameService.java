package com.legendstrumpcards.game.application;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.GameRules;
import com.legendstrumpcards.game.domain.OdiStat;
import com.legendstrumpcards.game.domain.StatComparator;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.CreateGameRequest;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;

@Service
public class GameService {

	private final JdbcTemplate jdbcTemplate;

	public GameService(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Transactional
	public GameStateDto createComputerGame(CreateGameRequest request) {
		GameRules.validateCardsEach(request.cardsEach());
		String difficulty = normalizeDifficulty(request.difficulty());
		if (!List.of("EASY", "MEDIUM", "HARD").contains(difficulty)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "difficulty must be EASY, MEDIUM, or HARD");
		}

		Long deckId = jdbcTemplate.query(
				"SELECT id FROM decks WHERE code = ? AND active = TRUE",
				rs -> rs.next() ? rs.getLong("id") : null,
				request.deck());
		if (deckId == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Deck not found: " + request.deck());
		}

		List<Long> legendIds = jdbcTemplate.query(
				"""
				SELECT l.id
				FROM legends l
				JOIN legend_stats s ON s.legend_id = l.id
				JOIN deck_cards dc ON dc.legend_id = l.id
				WHERE dc.deck_id = ? AND l.verified = TRUE AND l.active = TRUE
				""",
				(rs, rowNum) -> rs.getLong("id"),
				deckId);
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

		jdbcTemplate.update(
				"""
				INSERT INTO games (
					id, opponent_type, difficulty, cards_each, deck_id, game_seed,
					status, current_turn_player_id, tie_pot_card_count, round_count
				) VALUES (?, 'COMPUTER', ?, ?, ?, ?, 'PLAYING', NULL, 0, 0)
				""",
				gameId, difficulty, request.cardsEach(), deckId, seed);
		jdbcTemplate.update(
				"""
				INSERT INTO game_players (
					id, game_id, display_name, player_type, seat_number, card_count
				) VALUES (?, ?, ?, 'HUMAN', 1, ?)
				""",
				humanId, gameId,
				blankToDefault(request.displayName()),
				request.cardsEach());
		jdbcTemplate.update(
				"""
				INSERT INTO game_players (
					id, game_id, display_name, player_type, seat_number, card_count
				) VALUES (?, ?, 'Computer', 'COMPUTER', 2, ?)
				""",
				computerId, gameId, request.cardsEach());
		jdbcTemplate.update(
				"UPDATE games SET current_turn_player_id = ? WHERE id = ?",
				callerId, gameId);

		for (int i = 0; i < request.cardsEach(); i++) {
			jdbcTemplate.update(
					"""
					INSERT INTO game_cards (
						game_id, player_id, legend_id, deck_position, in_tie_pot
					) VALUES (?, ?, ?, ?, FALSE)
					""",
					gameId, humanId, selected.get(i), i);
			jdbcTemplate.update(
					"""
					INSERT INTO game_cards (
						game_id, player_id, legend_id, deck_position, in_tie_pot
					) VALUES (?, ?, ?, ?, FALSE)
					""",
					gameId, computerId, selected.get(request.cardsEach() + i), i);
		}
		return getGame(gameId);
	}

	@Transactional(readOnly = true)
	public GameStateDto getGame(UUID gameId) {
		GameRow game = findGame(gameId);
		UUID humanId = findPlayerId(game.gameId(), "HUMAN");
		UUID opponentId = findPlayerId(game.gameId(), "COMPUTER");
		CardDto humanTop = findTopCard(game.gameId(), humanId);

		RoundDto lastRound = findLastRound(game.gameId());
		return new GameStateDto(
				game.gameId(),
				game.status(),
				game.cardsEach(),
				game.difficulty(),
				countActiveCards(game.gameId(), humanId),
				countActiveCards(game.gameId(), opponentId),
				game.tiePotCardCount(),
				game.callerPlayerId(),
				game.winnerPlayerId(),
				humanTop,
				lastRound);
	}

	@Transactional
	public RoundPickResponseDto pick(UUID gameId, int roundNumber, String idempotencyKey, String requestedStat) {
		GameRow game = findGame(gameId);
		RoundDto existingRound = findRoundByNumber(gameId, roundNumber);
		if (existingRound != null) {
			return new RoundPickResponseDto(getGame(gameId), existingRound);
		}
		if (!"PLAYING".equals(game.status())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Game is already completed");
		}
		if (roundNumber != game.roundCount() + 1) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Expected round " + (game.roundCount() + 1) + ", received " + roundNumber);
		}
		if (idempotencyKey != null) {
			RoundDto existing = findRoundByIdempotency(gameId, idempotencyKey);
			if (existing != null) {
				return new RoundPickResponseDto(getGame(gameId), existing);
			}
		}

		UUID humanId = findPlayerId(gameId, "HUMAN");
		UUID computerId = findPlayerId(gameId, "COMPUTER");
		UUID callerId = game.callerPlayerId();
		CardDto callerTop = callerId.equals(humanId)
				? findTopCard(gameId, humanId)
				: findTopCard(gameId, computerId);
		CardDto opponentTop = callerId.equals(humanId)
				? findTopCard(gameId, computerId)
				: findTopCard(gameId, humanId);
		if (callerTop == null || opponentTop == null) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "No active top cards remain");
		}

		OdiStat stat = callerId.equals(humanId)
				? parseRequestedStat(requestedStat)
				: selectComputerStat(game.difficulty(), callerTop, game.gameSeed(), roundNumber);
		BigDecimal callerValue = statValue(stat, callerTop);
		BigDecimal opponentValue = statValue(stat, opponentTop);
		StatComparator.Result comparison = StatComparator.compare(stat, callerValue, opponentValue);

		Long callerCardId = findTopCardId(gameId, callerId);
		Long opponentCardId = findTopCardId(gameId, callerId.equals(humanId) ? computerId : humanId);
		UUID winnerId = comparison == StatComparator.Result.TIE
				? null
				: comparison == StatComparator.Result.LEFT ? callerId : (callerId.equals(humanId) ? computerId : humanId);
		int cardsTransferred = resolveCards(game, gameId, callerId, callerCardId, opponentCardId, winnerId);

		jdbcTemplate.update(
				"""
				INSERT INTO game_rounds (
					game_id, round_number, caller_player_id, picked_stat,
					player_card_id, opponent_card_id, player_value, opponent_value,
					winner_player_id, tie, cards_transferred, idempotency_key
				) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				ON CONFLICT (game_id, round_number) DO NOTHING
				""",
				gameId, roundNumber, callerId, stat.name(),
				callerCardId, opponentCardId, callerValue, opponentValue,
				winnerId, comparison == StatComparator.Result.TIE,
				cardsTransferred, idempotencyKey);

		jdbcTemplate.update(
				"UPDATE games SET round_count = round_count + 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				gameId);

		if (winnerId != null) {
			jdbcTemplate.update(
					"UPDATE games SET current_turn_player_id = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
					winnerId, gameId);
		}

		UUID humanOpponentId = humanId;
		int humanCount = countActiveCards(gameId, humanOpponentId);
		int computerCount = countActiveCards(gameId, computerId);
		if (humanCount == 0 || computerCount == 0) {
			UUID finalWinner = GameRules.winnerWhenOpponentHasNoCards(humanId, computerId, humanCount, computerCount);
			jdbcTemplate.update(
					"""
					UPDATE games
					SET status = 'COMPLETED', winner_player_id = ?, updated_at = CURRENT_TIMESTAMP
					WHERE id = ?
					""",
					finalWinner, gameId);
		}

		RoundDto round = findLastRound(gameId);
		return new RoundPickResponseDto(getGame(gameId), round);
	}

	private int resolveCards(
			GameRow game,
			UUID gameId,
			UUID callerId,
			Long callerCardId,
			Long opponentCardId,
			UUID winnerId) {
		if (winnerId == null) {
			jdbcTemplate.update(
					"UPDATE game_cards SET in_tie_pot = TRUE, player_id = NULL WHERE id IN (?, ?)",
					callerCardId, opponentCardId);
			int newPot = GameRules.tiePotCardCountAfterTie(game.tiePotCardCount());
			jdbcTemplate.update(
					"UPDATE games SET tie_pot_card_count = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
					newPot, gameId);
			UUID humanId = findPlayerId(gameId, "HUMAN");
			UUID computerId = findPlayerId(gameId, "COMPUTER");
			jdbcTemplate.update(
					"UPDATE game_players SET card_count = ? WHERE id = ?",
					countActiveCards(gameId, humanId), humanId);
			jdbcTemplate.update(
					"UPDATE game_players SET card_count = ? WHERE id = ?",
					countActiveCards(gameId, computerId), computerId);
			return 2;
		}

		Integer maxPosition = jdbcTemplate.query(
				"""
				SELECT COALESCE(MAX(deck_position), -1) AS max_position
				FROM game_cards
				WHERE game_id = ? AND player_id = ? AND in_tie_pot = FALSE
				""",
				rs -> rs.next() ? rs.getInt("max_position") : -1,
				gameId, winnerId);
		List<Long> cardIds = new ArrayList<>();
		cardIds.add(callerCardId);
		cardIds.add(opponentCardId);
		cardIds.addAll(jdbcTemplate.query(
				"""
				SELECT id FROM game_cards
				WHERE game_id = ? AND in_tie_pot = TRUE
				ORDER BY id
				""",
				(rs, rowNum) -> rs.getLong("id"),
				gameId));

		int position = maxPosition + 1;
		for (Long cardId : cardIds) {
			jdbcTemplate.update(
					"""
					UPDATE game_cards
					SET player_id = ?, deck_position = ?, in_tie_pot = FALSE
					WHERE id = ?
					""",
					winnerId, position++, cardId);
		}
		jdbcTemplate.update(
				"UPDATE games SET tie_pot_card_count = 0, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				gameId);

		UUID humanId = findPlayerId(gameId, "HUMAN");
		UUID computerId = findPlayerId(gameId, "COMPUTER");
		jdbcTemplate.update(
				"UPDATE game_players SET card_count = ? WHERE id = ?",
				countActiveCards(gameId, humanId), humanId);
		jdbcTemplate.update(
				"UPDATE game_players SET card_count = ? WHERE id = ?",
				countActiveCards(gameId, computerId), computerId);
		return cardIds.size();
	}

	private RoundDto findRoundByIdempotency(UUID gameId, String idempotencyKey) {
		return jdbcTemplate.query(
				"""
				SELECT round_number, caller_player_id, picked_stat, player_value, opponent_value,
				       player_card_id, opponent_card_id, winner_player_id, tie, cards_transferred
				FROM game_rounds
				WHERE game_id = ? AND idempotency_key = ?
				""",
				rs -> rs.next() ? mapRound(rs, gameId) : null,
				gameId, idempotencyKey);
	}

	private RoundDto findRoundByNumber(UUID gameId, int roundNumber) {
		return jdbcTemplate.query(
				"""
				SELECT round_number, caller_player_id, picked_stat, player_value, opponent_value,
				       player_card_id, opponent_card_id, winner_player_id, tie, cards_transferred
				FROM game_rounds
				WHERE game_id = ? AND round_number = ?
				""",
				rs -> rs.next() ? mapRound(rs, gameId) : null,
				gameId, roundNumber);
	}

	private RoundDto findLastRound(UUID gameId) {
		return jdbcTemplate.query(
				"""
				SELECT round_number, caller_player_id, picked_stat, player_value, opponent_value,
				       player_card_id, opponent_card_id, winner_player_id, tie, cards_transferred
				FROM game_rounds
				WHERE game_id = ?
				ORDER BY round_number DESC
				LIMIT 1
				""",
				rs -> rs.next() ? mapRound(rs, gameId) : null,
				gameId);
	}

	private RoundDto mapRound(java.sql.ResultSet rs, UUID gameId) throws java.sql.SQLException {
		int roundNumber = rs.getInt("round_number");
		UUID callerId = rs.getObject("caller_player_id", UUID.class);
		String pickedStat = rs.getString("picked_stat");
		BigDecimal humanValue = rs.getBigDecimal("player_value");
		BigDecimal opponentValue = rs.getBigDecimal("opponent_value");
		Long callerCardId = rs.getLong("player_card_id");
		Long opponentCardId = rs.getLong("opponent_card_id");

		UUID humanId = findPlayerId(gameId, "HUMAN");
		UUID computerId = findPlayerId(gameId, "COMPUTER");
		CardDto callerCard = findCardByGameCardId(gameId, callerCardId);
		CardDto revealedOpponentCard = findCardByGameCardId(gameId, opponentCardId);
		CardDto humanCard;
		CardDto opponentCard;
		if (callerId.equals(humanId)) {
			humanCard = callerCard;
			opponentCard = revealedOpponentCard;
		} else {
			humanCard = revealedOpponentCard;
			opponentCard = callerCard;
			humanValue = rs.getBigDecimal("opponent_value");
			opponentValue = rs.getBigDecimal("player_value");
		}
		UUID winnerId = rs.getObject("winner_player_id", UUID.class);
		return new RoundDto(
				roundNumber,
				pickedStat,
				humanValue,
				opponentValue,
				humanCard,
				opponentCard,
				winnerId,
				rs.getBoolean("tie"),
				rs.getInt("cards_transferred"));
	}

	private GameRow findGame(UUID gameId) {
		GameRow game = jdbcTemplate.query(
				"""
				SELECT id, status, cards_each, difficulty, game_seed,
				       current_turn_player_id, tie_pot_card_count, round_count, winner_player_id
				FROM games
				WHERE id = ?
				""",
				rs -> rs.next()
						? new GameRow(
								rs.getObject("id", UUID.class),
								rs.getString("status"),
								rs.getInt("cards_each"),
								rs.getString("difficulty"),
								rs.getLong("game_seed"),
								rs.getObject("current_turn_player_id", UUID.class),
								rs.getInt("tie_pot_card_count"),
								rs.getInt("round_count"),
								rs.getObject("winner_player_id", UUID.class))
						: null,
				gameId);
		if (game == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found: " + gameId);
		}
		return game;
	}

	private UUID findPlayerId(UUID gameId, String playerType) {
		return jdbcTemplate.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND player_type = ?",
				UUID.class,
				gameId, playerType);
	}

	private int countActiveCards(UUID gameId, UUID playerId) {
		Integer count = jdbcTemplate.queryForObject(
				"""
				SELECT COUNT(*)
				FROM game_cards
				WHERE game_id = ? AND player_id = ? AND in_tie_pot = FALSE
				""",
				Integer.class,
				gameId, playerId);
		return count == null ? 0 : count;
	}

	private Long findTopCardId(UUID gameId, UUID playerId) {
		return jdbcTemplate.query(
				"""
				SELECT id
				FROM game_cards
				WHERE game_id = ? AND player_id = ? AND in_tie_pot = FALSE
				ORDER BY deck_position
				LIMIT 1
				""",
				rs -> rs.next() ? rs.getLong("id") : null,
				gameId, playerId);
	}

	private CardDto findTopCard(UUID gameId, UUID playerId) {
		Long cardId = findTopCardId(gameId, playerId);
		return cardId == null ? null : findCardByGameCardId(gameId, cardId);
	}

	private CardDto findCardByGameCardId(UUID gameId, Long gameCardId) {
		return jdbcTemplate.query(
				"""
				SELECT l.id, l.name, l.country, l.role, l.rarity,
				       s.matches, s.runs, s.batting_average, s.strike_rate,
				       s.hundreds, s.highest_score, s.wickets, s.bowling_average,
				       s.economy, s.catches
				FROM game_cards gc
				JOIN legends l ON l.id = gc.legend_id
				JOIN legend_stats s ON s.legend_id = l.id
				WHERE gc.game_id = ? AND gc.id = ?
				""",
				rs -> rs.next() ? mapCard(rs) : null,
				gameId, gameCardId);
	}

	private CardDto mapCard(java.sql.ResultSet rs) throws java.sql.SQLException {
		return new CardDto(
				rs.getLong("id"),
				rs.getString("name"),
				rs.getString("country"),
				rs.getString("role"),
				rs.getString("rarity"),
				rs.getInt("matches"),
				rs.getInt("runs"),
				rs.getBigDecimal("batting_average"),
				rs.getBigDecimal("strike_rate"),
				rs.getInt("hundreds"),
				rs.getInt("highest_score"),
				rs.getInt("wickets"),
				rs.getBigDecimal("bowling_average"),
				rs.getBigDecimal("economy"),
				rs.getInt("catches"));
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
		Random random = new Random(seed ^ roundNumber);
		if ("EASY".equals(difficulty)) {
			return stats.get(random.nextInt(stats.size()));
		}
		OdiStat strongest = stats.get(0);
		BigDecimal strongestValue = statValue(strongest, card);
		for (OdiStat stat : stats) {
			BigDecimal value = statValue(stat, card);
			if (value != null && value.compareTo(strongestValue) > 0) {
				strongest = stat;
				strongestValue = value;
			}
		}
		if ("MEDIUM".equals(difficulty) && random.nextInt(100) >= 75) {
			return stats.get(random.nextInt(stats.size()));
		}
		return strongest;
	}

	private BigDecimal statValue(OdiStat stat, CardDto card) {
		return switch (stat) {
			case MATCHES -> BigDecimal.valueOf(card.matches());
			case RUNS -> BigDecimal.valueOf(card.runs());
			case BATTING_AVERAGE -> card.battingAverage();
			case STRIKE_RATE -> card.strikeRate();
			case HUNDREDS -> BigDecimal.valueOf(card.hundreds());
			case HIGHEST_SCORE -> BigDecimal.valueOf(card.highestScore());
			case WICKETS -> BigDecimal.valueOf(card.wickets());
			case BOWLING_AVERAGE -> card.bowlingAverage();
			case ECONOMY -> card.economy();
			case CATCHES -> BigDecimal.valueOf(card.catches());
		};
	}

	private String normalizeDifficulty(String difficulty) {
		return difficulty == null ? "" : difficulty.trim().toUpperCase();
	}

	private String blankToDefault(String displayName) {
		return displayName == null || displayName.isBlank() ? "Player" : displayName.trim();
	}

	private record GameRow(
			UUID gameId,
			String status,
			int cardsEach,
			String difficulty,
			long gameSeed,
			UUID callerPlayerId,
			int tiePotCardCount,
			int roundCount,
			UUID winnerPlayerId) {
	}
}
