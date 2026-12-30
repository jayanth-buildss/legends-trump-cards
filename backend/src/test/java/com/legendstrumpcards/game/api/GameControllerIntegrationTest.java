package com.legendstrumpcards.game.api;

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
import com.legendstrumpcards.legend.LegendStats;
import com.legendstrumpcards.legend.LegendStatsRepository;
import jakarta.persistence.EntityManager;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class GameControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private LegendStatsRepository legendStatsRepository;

	private Long deckId;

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
				"""
				INSERT INTO decks (code, name, active)
				VALUES ('TEST_CORE', 'Test Core', TRUE)
				RETURNING id
				""",
				Long.class);

		for (int i = 1; i <= 10; i++) {
			Long legendId = jdbcTemplate.queryForObject(
					"""
					INSERT INTO legends (
						external_id, name, country, role, era, rarity, source_url,
						stats_as_of, verified, active
					) VALUES (?, ?, 'India', 'BATTER', '2000S', 'CLASSIC',
						'https://verified.example.test/source', ?, TRUE, TRUE)
					RETURNING id
					""",
					Long.class,
					"test-player-" + i + "-india",
					"Test Player " + i,
					LocalDate.of(2025, 1, 1));
			jdbcTemplate.update(
					"""
					INSERT INTO legend_stats (
						legend_id, matches, runs, batting_average, strike_rate,
						hundreds, highest_score, wickets, bowling_average, economy,
						catches, batting_rating, bowling_rating, fielding_rating,
						experience_rating, overall_rating
					) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
					""",
					legendId,
					i * 10, i * 100, i * 5.0, i * 10.0,
					i, i * 20, i, i * 2.0, i * 0.5,
					i, i, i, i, i, i);
			jdbcTemplate.update(
					"INSERT INTO deck_cards (deck_id, legend_id) VALUES (?, ?)",
					deckId, legendId);
		}
	}

	@Test
	void createsHiddenGameAndResolvesIdempotentRoundWithReveal() throws Exception {
		String createJson = """
				{"deck":"TEST_CORE","cardsEach":5,"difficulty":"MEDIUM","displayName":"Tester"}
				""";
		mockMvc.perform(post("/api/games")
						.header("Content-Type", "application/json")
						.content(createJson))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.humanCardCount").value(5))
				.andExpect(jsonPath("$.opponentCardCount").value(5))
				.andExpect(jsonPath("$.humanTopCard").exists())
				.andExpect(jsonPath("$.opponentTopCard").doesNotExist())
				.andExpect(jsonPath("$.lastRound").doesNotExist());

		UUID gameId = jdbcTemplate.queryForObject("SELECT id FROM games LIMIT 1", UUID.class);
		UUID humanId = jdbcTemplate.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND player_type = 'HUMAN'",
				UUID.class, gameId);
		jdbcTemplate.update(
				"UPDATE games SET current_turn_player_id = ? WHERE id = ?",
				humanId, gameId);
		entityManager.clear();

		mockMvc.perform(post("/api/games/{gameId}/rounds/1/pick", gameId)
						.header("Idempotency-Key", "round-one-test")
						.header("Content-Type", "application/json")
						.content("{\"stat\":\"runs\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1))
				.andExpect(jsonPath("$.round.humanCard").exists())
				.andExpect(jsonPath("$.round.opponentCard").exists());

		mockMvc.perform(post("/api/games/{gameId}/rounds/1/pick", gameId)
						.header("Idempotency-Key", "round-one-test")
						.header("Content-Type", "application/json")
						.content("{\"stat\":\"runs\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1));

		mockMvc.perform(get("/api/games/{gameId}", gameId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.humanTopCard").exists())
				.andExpect(jsonPath("$.lastRound.humanCard").exists())
				.andExpect(jsonPath("$.lastRound.opponentCard").exists());
	}

	@Test
	void movesTiedCardsToPotAndTransfersPotAfterAWin() throws Exception {
		jdbcTemplate.update("""
				UPDATE legend_stats SET matches = 100, runs = 100, batting_average = 100,
				strike_rate = 100, hundreds = 100, highest_score = 100, wickets = 100,
				bowling_average = 100, economy = 100, catches = 100, batting_rating = 100,
				bowling_rating = 100, fielding_rating = 100, experience_rating = 100, overall_rating = 100
				""");
		entityManager.clear();
		mockMvc.perform(post("/api/games")
						.contentType("application/json")
						.content("{\"deck\":\"TEST_CORE\",\"cardsEach\":5,\"difficulty\":\"MEDIUM\",\"displayName\":\"Tester\"}"))
				.andExpect(status().isCreated());
		UUID gameId = jdbcTemplate.queryForObject("SELECT id FROM games LIMIT 1", UUID.class);
		UUID tieHumanId = jdbcTemplate.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND player_type = 'HUMAN'",
				UUID.class, gameId);
		jdbcTemplate.update(
				"UPDATE games SET current_turn_player_id = ? WHERE id = ?",
				tieHumanId, gameId);
		entityManager.clear();
		mockMvc.perform(post("/api/games/{gameId}/rounds/1/pick", gameId)
						.header("Idempotency-Key", "tie-round")
						.contentType("application/json")
						.content("{\"stat\":\"runs\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.tie").value(true))
				.andExpect(jsonPath("$.game.tiePotCardCount").value(2));

		UUID callerId = jdbcTemplate.queryForObject(
				"SELECT current_turn_player_id FROM games WHERE id = ?", UUID.class, gameId);
		UUID opponentId = jdbcTemplate.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND id <> ?",
				UUID.class, gameId, callerId);
		Long callerLegendId = jdbcTemplate.queryForObject("""
				SELECT gc.legend_id FROM game_cards gc
				WHERE gc.game_id = ? AND gc.player_id = ? AND gc.in_tie_pot = FALSE
				ORDER BY gc.deck_position LIMIT 1
				""", Long.class, gameId, callerId);
		Long opponentLegendId = jdbcTemplate.queryForObject("""
				SELECT gc.legend_id FROM game_cards gc
				WHERE gc.game_id = ? AND gc.player_id = ? AND gc.in_tie_pot = FALSE
				ORDER BY gc.deck_position LIMIT 1
				""", Long.class, gameId, opponentId);
		LegendStats callerStats = legendStatsRepository.findById(callerLegendId).orElseThrow();
		LegendStats opponentStats = legendStatsRepository.findById(opponentLegendId).orElseThrow();
		callerStats.setMatches(200);
		opponentStats.setMatches(50);
		legendStatsRepository.saveAndFlush(callerStats);
		legendStatsRepository.saveAndFlush(opponentStats);

		mockMvc.perform(post("/api/games/{gameId}/rounds/2/pick", gameId)
						.header("Idempotency-Key", "win-round")
						.contentType("application/json")
						.content("{\"stat\":\"matches\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.tie").value(false))
				.andExpect(jsonPath("$.game.tiePotCardCount").value(0));
	}
}
