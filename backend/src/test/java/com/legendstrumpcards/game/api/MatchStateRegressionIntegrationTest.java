package com.legendstrumpcards.game.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.legendstrumpcards.TestcontainersConfiguration;

import jakarta.persistence.EntityManager;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class MatchStateRegressionIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private Long deckId;
	private Long viratId;
	private Long sanathId;
	private Long flintoffId;
	private final Long[] fillerIds = new Long[7];

	@BeforeEach
	void setUp() {
		jdbcTemplate.update("DELETE FROM rooms");
		jdbcTemplate.update("DELETE FROM room_players");
		jdbcTemplate.update("DELETE FROM game_rounds");
		jdbcTemplate.update("DELETE FROM game_cards");
		jdbcTemplate.update("DELETE FROM games");
		jdbcTemplate.update("DELETE FROM game_players");
		jdbcTemplate.update("DELETE FROM deck_cards");
		jdbcTemplate.update("DELETE FROM legend_stats");
		jdbcTemplate.update("DELETE FROM legends");
		jdbcTemplate.update("DELETE FROM decks");

		deckId = jdbcTemplate.queryForObject(
				"INSERT INTO decks (code, name, active) VALUES ('REG_DECK', 'Regression Deck', TRUE) RETURNING id",
				Long.class);

		viratId = insertLegend("virat-kohli-india", "Virat Kohli", "India", "BATTER", "2010S", "LEGEND",
				325, 15449, "58.74", "94.78", 57, 183, 5, "136.00", "6.16", 173, 91);
		sanathId = insertLegend("sanath-jayasuriya-sri-lanka", "Sanath Jayasuriya", "Sri Lanka", "ALL_ROUNDER", "2000S", "EPIC",
				445, 13430, "32.36", "91.21", 28, 189, 323, "36.75", "4.79", 123, 81);
		flintoffId = insertLegend("andrew-flintoff-england", "Andrew Flintoff", "England", "ALL_ROUNDER", "2000S", "RARE",
				141, 3394, "32.01", "88.82", 3, 123, 169, "24.38", "4.39", 47, 73);

		for (int i = 0; i < 7; i++) {
			fillerIds[i] = insertLegend("filler-" + (i + 1) + "-test", "Filler " + (i + 1), "India", "BATTER", "2010S", "CLASSIC",
					100, 3000 + i * 100, "35.00", "85.00", 5, 120, 10, "40.00", "5.50", 40, 55);
		}
	}

	private UUID seedFiveCardGame(boolean humanCallsFirst) {
		UUID gameId = UUID.randomUUID();
		UUID humanId = UUID.randomUUID();
		UUID cpuId = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO games (id, opponent_type, difficulty, cards_each, deck_id, game_seed, status, round_count, tie_pot_card_count, version)
				VALUES (?, 'COMPUTER', 'HARD', 5, ?, 42, 'PLAYING', 0, 0, 0)
				""", gameId, deckId);
		jdbcTemplate.update("""
				INSERT INTO game_players (id, game_id, display_name, player_type, seat_number, card_count)
				VALUES (?, ?, 'Player', 'HUMAN', 1, 5), (?, ?, 'Computer', 'COMPUTER', 2, 5)
				""", humanId, gameId, cpuId, gameId);
		jdbcTemplate.update("UPDATE games SET current_turn_player_id = ? WHERE id = ?", humanCallsFirst ? humanId : cpuId, gameId);
		jdbcTemplate.update("""
				INSERT INTO game_cards (game_id, player_id, legend_id, deck_position, in_tie_pot) VALUES
				(?, ?, ?, 0, FALSE), (?, ?, ?, 1, FALSE), (?, ?, ?, 2, FALSE), (?, ?, ?, 3, FALSE), (?, ?, ?, 4, FALSE),
				(?, ?, ?, 0, FALSE), (?, ?, ?, 1, FALSE), (?, ?, ?, 2, FALSE), (?, ?, ?, 3, FALSE), (?, ?, ?, 4, FALSE)
				""",
				gameId, humanId, viratId,
				gameId, humanId, sanathId,
				gameId, humanId, fillerIds[0],
				gameId, humanId, fillerIds[1],
				gameId, humanId, fillerIds[2],
				gameId, cpuId, flintoffId,
				gameId, cpuId, fillerIds[3],
				gameId, cpuId, fillerIds[4],
				gameId, cpuId, fillerIds[5],
				gameId, cpuId, fillerIds[6]);
		entityManager.clear();
		return gameId;
	}

	private Long insertLegend(
			String externalId, String name, String country, String role, String era, String rarity,
			int matches, int runs, String batAvg, String sr, int hundreds, int hs,
			int wickets, String bowlAvg, String econ, int catches, int ovr) {
		Long id = jdbcTemplate.queryForObject("""
				INSERT INTO legends (external_id, name, country, role, era, rarity, source_url, stats_as_of, verified, active)
				VALUES (?, ?, ?, ?, ?, ?, 'https://example.test/stats', ?, TRUE, TRUE)
				RETURNING id
				""", Long.class, externalId, name, country, role, era, rarity, LocalDate.of(2026, 12, 30));
		jdbcTemplate.update("""
				INSERT INTO legend_stats (legend_id, matches, runs, batting_average, strike_rate, hundreds, highest_score,
					wickets, bowling_average, economy, catches, overall_rating)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				""", id, matches, runs, new BigDecimal(batAvg), new BigDecimal(sr), hundreds, hs,
				wickets, new BigDecimal(bowlAvg), new BigDecimal(econ), catches, ovr);
		jdbcTemplate.update("INSERT INTO deck_cards (deck_id, legend_id) VALUES (?, ?)", deckId, id);
		return id;
	}

	@Test
	void viratBattingAverageCallMatchesRoundDtoAndDoesNotBleedNextCard() throws Exception {
		UUID gameId = seedFiveCardGame(true);

		mockMvc.perform(post("/api/games/{gameId}/rounds/1/pick", gameId)
						.header("Idempotency-Key", "vk-avg-r1")
						.contentType("application/json")
						.content("{\"stat\":\"battingAverage\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1))
				.andExpect(jsonPath("$.round.pickedStat").value("BATTING_AVERAGE"))
				.andExpect(jsonPath("$.round.callerIsHuman").value(true))
				.andExpect(jsonPath("$.round.humanCard.name").value("Virat Kohli"))
				.andExpect(jsonPath("$.round.opponentCard.name").value("Andrew Flintoff"))
				.andExpect(jsonPath("$.round.humanValue").value(58.74))
				.andExpect(jsonPath("$.round.opponentValue").value(32.01))
				.andExpect(jsonPath("$.round.winnerIsHuman").value(true))
				.andExpect(jsonPath("$.round.tie").value(false))
				.andExpect(jsonPath("$.round.cardsTransferred").value(2))
				.andExpect(jsonPath("$.game.humanCardCount").value(6))
				.andExpect(jsonPath("$.game.opponentCardCount").value(4))
				.andExpect(jsonPath("$.game.callerIsViewer").value(true))
				.andExpect(jsonPath("$.game.humanTopCard.name").value("Sanath Jayasuriya"))
				.andExpect(jsonPath("$.round.humanCard.battingRating").doesNotExist())
				.andExpect(jsonPath("$.round.humanCard.bowlingRating").doesNotExist())
				.andExpect(jsonPath("$.round.humanCard.fieldingRating").doesNotExist())
				.andExpect(jsonPath("$.round.humanCard.experienceRating").doesNotExist());
	}

	@Test
	void humanPickDuringComputerTurnIsRejectedAndComputerTurnEndpointResolves() throws Exception {
		UUID gameId = seedFiveCardGame(false);

		// Human pick MUST be rejected with 409 instead of silently swapping to a computer stat.
		mockMvc.perform(post("/api/games/{gameId}/rounds/1/pick", gameId)
						.header("Idempotency-Key", "wrong-turn-pick")
						.contentType("application/json")
						.content("{\"stat\":\"battingAverage\"}"))
				.andExpect(status().isConflict());

		// Dedicated computer-turn endpoint resolves the round with authoritative callerIsHuman=false.
		mockMvc.perform(post("/api/games/{gameId}/rounds/1/computer-turn", gameId)
						.header("Idempotency-Key", "cpu-turn-1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1))
				.andExpect(jsonPath("$.round.callerIsHuman").value(false))
				.andExpect(jsonPath("$.round.humanCard.name").value("Virat Kohli"))
				.andExpect(jsonPath("$.round.opponentCard.name").value("Andrew Flintoff"));

		// Replay with same idempotency key returns same round without advancing.
		mockMvc.perform(post("/api/games/{gameId}/rounds/1/computer-turn", gameId)
						.header("Idempotency-Key", "cpu-turn-1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1));
	}
}
