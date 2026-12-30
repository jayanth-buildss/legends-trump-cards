package com.legendstrumpcards.game.infrastructure;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.legendstrumpcards.game.dto.RoundDto;

@Repository
public class GameRoundRepository {

	private final JdbcTemplate jdbcTemplate;
	private final GameCardRepository cardRepository;
	private final GameRepository gameRepository;

	public GameRoundRepository(
			JdbcTemplate jdbcTemplate,
			GameCardRepository cardRepository,
			GameRepository gameRepository) {
		this.jdbcTemplate = jdbcTemplate;
		this.cardRepository = cardRepository;
		this.gameRepository = gameRepository;
	}

	public RoundDto findByNumber(UUID gameId, int roundNumber) {
		return jdbcTemplate.query(
				"""
				SELECT round_number, caller_player_id, picked_stat, player_value, opponent_value,
				       player_card_id, opponent_card_id, winner_player_id, tie, cards_transferred
				FROM game_rounds
				WHERE game_id = ? AND round_number = ?
				""",
				rs -> rs.next() ? map(rs, gameId) : null,
				gameId, roundNumber);
	}

	public RoundDto findByIdempotencyKey(UUID gameId, String idempotencyKey) {
		if (idempotencyKey == null) {
			return null;
		}
		return jdbcTemplate.query(
				"""
				SELECT round_number, caller_player_id, picked_stat, player_value, opponent_value,
				       player_card_id, opponent_card_id, winner_player_id, tie, cards_transferred
				FROM game_rounds
				WHERE game_id = ? AND idempotency_key = ?
				""",
				rs -> rs.next() ? map(rs, gameId) : null,
				gameId, idempotencyKey);
	}

	public RoundDto findLast(UUID gameId) {
		return jdbcTemplate.query(
				"""
				SELECT round_number, caller_player_id, picked_stat, player_value, opponent_value,
				       player_card_id, opponent_card_id, winner_player_id, tie, cards_transferred
				FROM game_rounds
				WHERE game_id = ?
				ORDER BY round_number DESC
				LIMIT 1
				""",
				rs -> rs.next() ? map(rs, gameId) : null,
				gameId);
	}

	public void insert(
			UUID gameId,
			int roundNumber,
			UUID callerId,
			String pickedStat,
			Long callerCardId,
			Long opponentCardId,
			BigDecimal callerValue,
			BigDecimal opponentValue,
			UUID winnerId,
			boolean tie,
			int cardsTransferred,
			String idempotencyKey) {
		jdbcTemplate.update(
				"""
				INSERT INTO game_rounds (
					game_id, round_number, caller_player_id, picked_stat,
					player_card_id, opponent_card_id, player_value, opponent_value,
					winner_player_id, tie, cards_transferred, idempotency_key
				) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				ON CONFLICT (game_id, round_number) DO NOTHING
				""",
				gameId, roundNumber, callerId, pickedStat,
				callerCardId, opponentCardId, callerValue, opponentValue,
				winnerId, tie, cardsTransferred, idempotencyKey);
	}

	private RoundDto map(ResultSet rs, UUID gameId) throws SQLException {
		int roundNumber = rs.getInt("round_number");
		UUID callerId = rs.getObject("caller_player_id", UUID.class);
		BigDecimal callerValue = rs.getBigDecimal("player_value");
		BigDecimal opponentValue = rs.getBigDecimal("opponent_value");
		Long callerCardId = rs.getLong("player_card_id");
		Long opponentCardId = rs.getLong("opponent_card_id");

		UUID humanId = gameRepository.findPlayerId(gameId, "HUMAN");
		UUID opponentId;
		try {
			opponentId = gameRepository.findPlayerId(gameId, "COMPUTER");
		} catch (org.springframework.dao.EmptyResultDataAccessException exception) {
			opponentId = gameRepository.findPlayerId(gameId, "GUEST");
		}
		var callerCard = cardRepository.findCard(gameId, callerCardId);
		var opponentCard = cardRepository.findCard(gameId, opponentCardId);
		var humanCard = callerCard;
		var revealedOpponentCard = opponentCard;
		if (!callerId.equals(humanId)) {
			humanCard = opponentCard;
			revealedOpponentCard = callerCard;
			callerValue = rs.getBigDecimal("opponent_value");
			opponentValue = rs.getBigDecimal("player_value");
		}
		UUID winnerId = rs.getObject("winner_player_id", UUID.class);
		return new RoundDto(
				roundNumber,
				rs.getString("picked_stat"),
				callerId.equals(humanId) ? callerValue : callerValue,
				callerId.equals(humanId) ? opponentValue : opponentValue,
				humanCard,
				revealedOpponentCard,
				winnerId,
				rs.getBoolean("tie"),
				rs.getInt("cards_transferred"));
	}
}
