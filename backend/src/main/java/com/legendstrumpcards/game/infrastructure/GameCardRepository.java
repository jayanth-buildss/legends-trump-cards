package com.legendstrumpcards.game.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.legendstrumpcards.game.dto.CardDto;

@Repository
public class GameCardRepository {

	private final JdbcTemplate jdbcTemplate;
	private final CardMapper cardMapper;

	public GameCardRepository(JdbcTemplate jdbcTemplate, CardMapper cardMapper) {
		this.jdbcTemplate = jdbcTemplate;
		this.cardMapper = cardMapper;
	}

	public void insert(UUID gameId, UUID playerId, Long legendId, int position) {
		jdbcTemplate.update(
				"""
				INSERT INTO game_cards (
					game_id, player_id, legend_id, deck_position, in_tie_pot
				) VALUES (?, ?, ?, ?, FALSE)
				""",
				gameId, playerId, legendId, position);
	}

	public Long findTopCardId(UUID gameId, UUID playerId) {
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

	public CardDto findTopCard(UUID gameId, UUID playerId) {
		Long cardId = findTopCardId(gameId, playerId);
		return cardId == null ? null : findCard(gameId, cardId);
	}

	public CardDto findCard(UUID gameId, Long gameCardId) {
		return jdbcTemplate.query(
				"""
				SELECT l.id, l.name, l.country, l.role, l.rarity,
				       s.matches, s.runs, s.batting_average, s.strike_rate,
				       s.hundreds, s.highest_score, s.wickets, s.bowling_average,
				       s.economy, s.catches,
				       s.batting_rating, s.bowling_rating, s.fielding_rating,
				       s.experience_rating, s.overall_rating
				FROM game_cards gc
				JOIN legends l ON l.id = gc.legend_id
				JOIN legend_stats s ON s.legend_id = l.id
				WHERE gc.game_id = ? AND gc.id = ?
				""",
				rs -> rs.next() ? cardMapper.map(rs) : null,
				gameId, gameCardId);
	}

	public int countActive(UUID gameId, UUID playerId) {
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

	public Integer maxPosition(UUID gameId, UUID playerId) {
		return jdbcTemplate.query(
				"""
				SELECT COALESCE(MAX(deck_position), -1) AS max_position
				FROM game_cards
				WHERE game_id = ? AND player_id = ? AND in_tie_pot = FALSE
				""",
				rs -> rs.next() ? rs.getInt("max_position") : -1,
				gameId, playerId);
	}

	public void moveToTiePot(Long callerCardId, Long opponentCardId) {
		jdbcTemplate.update(
				"UPDATE game_cards SET in_tie_pot = TRUE, player_id = NULL WHERE id IN (?, ?)",
				callerCardId, opponentCardId);
	}

	public List<Long> findTiePotCardIds(UUID gameId) {
		return jdbcTemplate.query(
				"""
				SELECT id FROM game_cards
				WHERE game_id = ? AND in_tie_pot = TRUE
				ORDER BY id
				""",
				(rs, rowNum) -> rs.getLong("id"),
				gameId);
	}

	public void transferToPlayer(Long cardId, UUID playerId, int position) {
		jdbcTemplate.update(
				"""
				UPDATE game_cards
				SET player_id = ?, deck_position = ?, in_tie_pot = FALSE
				WHERE id = ?
				""",
				playerId, position, cardId);
	}
}
