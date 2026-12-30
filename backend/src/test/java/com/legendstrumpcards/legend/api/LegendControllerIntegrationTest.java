package com.legendstrumpcards.legend.api;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendEra;
import com.legendstrumpcards.legend.domain.LegendStats;
import com.legendstrumpcards.legend.domain.Rarity;
import com.legendstrumpcards.legend.infrastructure.LegendRepository;
import com.legendstrumpcards.legend.infrastructure.LegendStatsRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.legendstrumpcards.TestcontainersConfiguration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class LegendControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private LegendRepository legendRepository;

	@Autowired
	private LegendStatsRepository statsRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long verifiedId;

	@BeforeEach
	void setUp() {
		jdbcTemplate.update("DELETE FROM rooms");
		jdbcTemplate.update("DELETE FROM room_players");
		jdbcTemplate.update("DELETE FROM game_rounds");
		jdbcTemplate.update("DELETE FROM game_cards");
		jdbcTemplate.update("DELETE FROM games");
		jdbcTemplate.update("DELETE FROM game_players");
		jdbcTemplate.update("DELETE FROM deck_cards");
		statsRepository.deleteAll();
		legendRepository.deleteAll();

		Legend verified = legendRepository.save(new Legend(
				"Example Legend",
				"India",
				"Batsman",
				LegendEra.ERA_2000S,
				Rarity.LEGEND,
				null,
				"https://example.com/source",
				LocalDate.of(2025, 1, 1),
				true));
		verifiedId = verified.getId();
		statsRepository.save(new LegendStats(
				verified,
				100,
				5000,
				new BigDecimal("50.00"),
				new BigDecimal("85.00"),
				10,
				150,
				0,
				null,
				null,
				50,
				88));

		legendRepository.save(new Legend(
				"Unverified Player",
				"India",
				"Batsman",
				LegendEra.ERA_2020S,
				Rarity.RARE,
				null,
				null,
				null,
				false));
	}

	@Test
	void listsVerifiedLegendsWithFiltersAndPagination() throws Exception {
		mockMvc.perform(get("/api/legends")
						.param("era", "2000S")
						.param("country", "India")
						.param("role", "Batsman")
						.param("rarity", "LEGEND")
						.param("search", "Example")
						.param("page", "0")
						.param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(verifiedId))
				.andExpect(jsonPath("$.content[0].name").value("Example Legend"));
	}

	@Test
	void returnsLegendDetail() throws Exception {
		mockMvc.perform(get("/api/legends/{id}", verifiedId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Example Legend"))
				.andExpect(jsonPath("$.stats.matches").value(100))
				.andExpect(jsonPath("$.stats.runs").value(5000));
	}

	@Test
	void returnsNotFoundForUnknownOrUnverifiedLegend() throws Exception {
		mockMvc.perform(get("/api/legends/{id}", 999999999L))
				.andExpect(status().isNotFound());

		Legend unverified = legendRepository.findAll().stream()
				.filter(legend -> !legend.isVerified())
				.findFirst()
				.orElseThrow();
		mockMvc.perform(get("/api/legends/{id}", unverified.getId()))
				.andExpect(status().isNotFound());
	}
}
