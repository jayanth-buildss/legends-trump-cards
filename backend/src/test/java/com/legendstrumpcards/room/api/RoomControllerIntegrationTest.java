package com.legendstrumpcards.room.api;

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
import org.springframework.test.web.servlet.MvcResult;

import com.legendstrumpcards.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class RoomControllerIntegrationTest {
	@Autowired MockMvc mockMvc;
	@Autowired JdbcTemplate jdbc;

	@BeforeEach
	void setUp() {
		jdbc.update("DELETE FROM rooms");
		jdbc.update("DELETE FROM room_players");
		jdbc.update("DELETE FROM game_rounds");
		jdbc.update("DELETE FROM game_cards");
		jdbc.update("DELETE FROM games");
		jdbc.update("DELETE FROM game_players");
		jdbc.update("DELETE FROM deck_cards");
		jdbc.update("DELETE FROM legend_stats");
		jdbc.update("DELETE FROM legends");
		jdbc.update("DELETE FROM decks");

		Long deckId = jdbc.queryForObject(
				"INSERT INTO decks (code, name, active) VALUES ('ROOM_TEST', 'Room Test', TRUE) RETURNING id",
				Long.class);
		for (int i = 1; i <= 10; i++) {
			Long legendId = jdbc.queryForObject("""
					INSERT INTO legends (external_id, name, country, role, era, rarity, source_url, stats_as_of, verified, active)
					VALUES (?, ?, 'India', 'BATTER', '2000S', 'CLASSIC',
					        'https://verified.example.test/source', ?, TRUE, TRUE) RETURNING id
					""", Long.class, "room-player-" + i + "-india", "Room Player " + i, LocalDate.of(2025, 1, 1));
			jdbc.update("""
					INSERT INTO legend_stats (legend_id, matches, runs, batting_average, strike_rate,
						hundreds, highest_score, wickets, bowling_average, economy, catches, overall_rating)
					VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
					""", legendId, i * 10, i * 100, i * 5.0, i * 10.0, i, i * 20,
					i, i * 2.0, i * 0.5, i, i);
			jdbc.update("INSERT INTO deck_cards (deck_id, legend_id) VALUES (?, ?)", deckId, legendId);
		}
	}

	@Test
	void createJoinStartPickReconnectRematchAndHiddenState() throws Exception {
		MvcResult create = mockMvc.perform(post("/api/rooms")
						.contentType("application/json")
						.content("{\"hostDisplayName\":\"Host\",\"cardsEach\":5,\"deckCode\":\"ROOM_TEST\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.roomCode").exists())
				.andExpect(jsonPath("$.hostGuestToken").exists())
				.andReturn();
		String createBody = create.getResponse().getContentAsString();
		String roomCode = JsonPath.read(createBody, "$.roomCode");
		String hostToken = JsonPath.read(createBody, "$.hostGuestToken");

		MvcResult join = mockMvc.perform(post("/api/rooms/{roomCode}/join", roomCode)
						.contentType("application/json")
						.content("{\"displayName\":\"Guest\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.guestGuestToken").exists())
				.andReturn();
		String guestToken = JsonPath.read(join.getResponse().getContentAsString(), "$.guestGuestToken");

		mockMvc.perform(get("/api/rooms/{roomCode}", roomCode)
						.header("X-Guest-Token", "wrong"))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/rooms/{roomCode}", roomCode)
						.header("X-Guest-Token", hostToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("READY"))
				.andExpect(jsonPath("$.viewerRole").value("HOST"))
				.andExpect(jsonPath("$.players[0].currentPlayer").value(true))
				.andExpect(jsonPath("$.players[0].isCaller").value(true))
				.andExpect(jsonPath("$.players[1].currentPlayer").value(false));

		mockMvc.perform(get("/api/rooms/{roomCode}", roomCode)
						.header("X-Guest-Token", guestToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("READY"))
				.andExpect(jsonPath("$.viewerRole").value("GUEST"))
				.andExpect(jsonPath("$.players[0].currentPlayer").value(false))
				.andExpect(jsonPath("$.players[1].currentPlayer").value(true))
				.andExpect(jsonPath("$.players[1].isCaller").value(true));

		// Guest cannot start the match (403 Forbidden).
		mockMvc.perform(post("/api/rooms/{roomCode}/start", roomCode)
						.header("X-Guest-Token", guestToken))
				.andExpect(status().isForbidden());

		MvcResult start = mockMvc.perform(post("/api/rooms/{roomCode}/start", roomCode)
						.header("X-Guest-Token", hostToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PLAYING"))
				.andExpect(jsonPath("$.gameId").exists())
				.andReturn();
		UUID gameId = UUID.fromString(JsonPath.read(
				start.getResponse().getContentAsString(), "$.gameId"));

		// Duplicate host start is idempotent and returns the same active gameId.
		mockMvc.perform(post("/api/rooms/{roomCode}/start", roomCode)
						.header("X-Guest-Token", hostToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PLAYING"))
				.andExpect(jsonPath("$.gameId").value(gameId.toString()));

		UUID currentTurn = jdbc.queryForObject(
				"SELECT current_turn_player_id FROM games WHERE id = ?", UUID.class, gameId);
		UUID hostGameId = jdbc.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND player_type = 'HUMAN'",
				UUID.class, gameId);
		UUID guestGameId = jdbc.queryForObject(
				"SELECT id FROM game_players WHERE game_id = ? AND player_type = 'GUEST'",
				UUID.class, gameId);
		String callerToken = currentTurn.equals(hostGameId) ? hostToken : guestToken;
		String wrongToken = currentTurn.equals(hostGameId) ? guestToken : hostToken;

		mockMvc.perform(post("/api/rooms/{roomCode}/games/{gameId}/rounds/1/pick", roomCode, gameId)
						.header("X-Guest-Token", wrongToken)
						.header("Idempotency-Key", "wrong-turn-key")
						.contentType("application/json")
						.content("{\"stat\":\"runs\"}"))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/rooms/{roomCode}/games/{gameId}/rounds/1/pick", roomCode, gameId)
						.header("X-Guest-Token", callerToken)
						.header("Idempotency-Key", "room-round-1")
						.contentType("application/json")
						.content("{\"stat\":\"runs\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1))
				.andExpect(jsonPath("$.round.humanCard").exists())
				.andExpect(jsonPath("$.round.opponentCard").exists());

		mockMvc.perform(post("/api/rooms/{roomCode}/games/{gameId}/rounds/1/pick", roomCode, gameId)
						.header("X-Guest-Token", callerToken)
						.header("Idempotency-Key", "room-round-1")
						.contentType("application/json")
						.content("{\"stat\":\"runs\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.round.roundNumber").value(1));

		mockMvc.perform(post("/api/rooms/{roomCode}/reconnect", roomCode)
						.header("X-Guest-Token", guestToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.gameId").value(gameId.toString()));

		mockMvc.perform(post("/api/rooms/{roomCode}/rematch", roomCode)
						.header("X-Guest-Token", hostToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PLAYING"))
				.andExpect(jsonPath("$.gameId").exists());

		// Heartbeat updates presence cleanly.
		mockMvc.perform(post("/api/rooms/{roomCode}/heartbeat", roomCode)
						.header("X-Guest-Token", guestToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("PLAYING"));

		// Guest leaves mid-match -> room becomes ABANDONED, idempotent, closed room rejects further actions with 409.
		mockMvc.perform(post("/api/rooms/{roomCode}/leave", roomCode)
						.header("X-Guest-Token", guestToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ABANDONED"))
				.andExpect(jsonPath("$.closedReason").value("PLAYER_LEFT"))
				.andExpect(jsonPath("$.closedByRole").value("GUEST"));

		mockMvc.perform(post("/api/rooms/{roomCode}/leave", roomCode)
						.header("X-Guest-Token", guestToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ABANDONED"));

		mockMvc.perform(post("/api/rooms/{roomCode}/start", roomCode)
						.header("X-Guest-Token", hostToken))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/rooms/{roomCode}/join", roomCode)
						.contentType("application/json")
						.content("{\"displayName\":\"LateJoiner\"}"))
				.andExpect(status().isConflict());
	}
}
