package com.legendstrumpcards.game.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class JdbcGameRepository implements GameRepository {

	private final JdbcTemplate jdbcTemplate;

	public JdbcGameRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Long findActiveDeckId(String deckCode) {
		return jdbcTemplate.query(
				"SELECT id FROM decks WHERE code = ? AND active = TRUE",
				rs -> rs.next() ? rs.getLong("id") : null,
				deckCode);
	}

	@Override
	public List<Long> findEligibleLegendIds(Long deckId) {
		return jdbcTemplate.query(
				"""
				SELECT l.id
				FROM legends l
				JOIN legend_stats s ON s.legend_id = l.id
				JOIN deck_cards dc ON dc.legend_id = l.id
				WHERE dc.deck_id = ? AND l.verified = TRUE AND l.active = TRUE
				""",
				(rs, rowNum) -> rs.getLong("id"),
				deckId);
	}

	@Override
	public void insertGame(UUID gameId, String difficulty, int cardsEach, Long deckId, long seed) {
		jdbcTemplate.update(
				"""
				INSERT INTO games (
					id, opponent_type, difficulty, cards_each, deck_id, game_seed,
					status, tie_pot_card_count, round_count
				) VALUES (?, 'COMPUTER', ?, ?, ?, ?, 'PLAYING', 0, 0)
				""",
				gameId, difficulty, cardsEach, deckId, seed);
	}

	@Override
	public void insertFriendGame(UUID gameId, String difficulty, int cardsEach, Long deckId, long seed) {
		jdbcTemplate.update(
				"""
				INSERT INTO games (
					id, opponent_type, difficulty, cards_each, deck_id, game_seed,
					status, tie_pot_card_count, round_count
				) VALUES (?, 'FRIEND', ?, ?, ?, ?, 'PLAYING', 0, 0)
				""",
				gameId, difficulty, cardsEach, deckId, seed);
	}

	@Override
	public void insertPlayer(UUID playerId, UUID gameId, String displayName, String playerType, int seat, int cardCount) {
		jdbcTemplate.update(
				"""
				INSERT INTO game_players (
					id, game_id, display_name, player_type, seat_number, card_count
				) VALUES (?, ?, ?, ?, ?, ?)
				""",
				playerId, gameId, displayName, playerType, seat, cardCount);
	}

	@Override
	public void setCurrentTurn(UUID gameId, UUID callerId) {
		jdbcTemplate.update(
				"UPDATE games SET current_turn_player_id = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				callerId, gameId);
	}

	@Override
	public GameRow findById(UUID gameId) {
		GameRow game = jdbcTemplate.query(
				"""
				SELECT id, status, cards_each, difficulty, game_seed,
				       current_turn_player_id, tie_pot_card_count, round_count, winner_player_id
				FROM games
				WHERE id = ?
				""",
				rs -> rs.next() ? map(rs) : null,
				gameId);
		if (game == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found: " + gameId);
		}
		return game;
	}

	@Override
	public GameRow lockById(UUID gameId) {
		GameRow game = jdbcTemplate.query(
				"""
				SELECT id, status, cards_each, difficulty, game_seed,
				       current_turn_player_id, tie_pot_card_count, round_count, winner_player_id
				FROM games
				WHERE id = ?
				FOR UPDATE
				""",
				rs -> rs.next() ? map(rs) : null,
				gameId);
		if (game == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found: " + gameId);
		}
		return game;
	}

	@Override
	public UUID findPlayerId(UUID gameId, String playerType) {
		return jdbcTemplate.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND player_type = ?",
				UUID.class,
				gameId, playerType);
	}

	@Override
	public void updateTurn(UUID gameId, UUID callerId) {
		jdbcTemplate.update(
				"UPDATE games SET current_turn_player_id = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				callerId, gameId);
	}

	@Override
	public void complete(UUID gameId, UUID winnerId) {
		jdbcTemplate.update(
				"""
				UPDATE games
				SET status = 'COMPLETED', winner_player_id = ?, updated_at = CURRENT_TIMESTAMP
				WHERE id = ?
				""",
				winnerId, gameId);
	}

	@Override
	public void incrementRoundCount(UUID gameId) {
		jdbcTemplate.update(
				"UPDATE games SET round_count = round_count + 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				gameId);
	}

	@Override
	public void updateTiePot(UUID gameId, int count) {
		jdbcTemplate.update(
				"UPDATE games SET tie_pot_card_count = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				count, gameId);
	}

	@Override
	public void updatePlayerCardCount(UUID playerId, int count) {
		jdbcTemplate.update("UPDATE game_players SET card_count = ? WHERE id = ?", count, playerId);
	}

	private GameRow map(java.sql.ResultSet rs) throws java.sql.SQLException {
		return new GameRow(
				rs.getObject("id", UUID.class),
				rs.getString("status"),
				rs.getInt("cards_each"),
				rs.getString("difficulty"),
				rs.getLong("game_seed"),
				rs.getObject("current_turn_player_id", UUID.class),
				rs.getInt("tie_pot_card_count"),
				rs.getInt("round_count"),
				rs.getObject("winner_player_id", UUID.class));
	}
}
