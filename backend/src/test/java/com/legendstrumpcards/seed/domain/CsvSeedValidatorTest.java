package com.legendstrumpcards.seed.domain;

import com.legendstrumpcards.legend.domain.Legend;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import static org.junit.jupiter.api.Assertions.*;

class CsvSeedValidatorTest {
	private final CsvSeedValidator validator = new CsvSeedValidator();

	@Test
	void validatesExactlyOneHundredAndTwentyUniqueRows() throws IOException {
		List<SeedRow> all = new java.util.ArrayList<>();
		for (String file : List.of("data/seed/legend-core-60.csv", "data/seed/era-stars-60.csv")) {
			String csv = new String(new ClassPathResource(file).getContentAsByteArray(), StandardCharsets.UTF_8);
			all.addAll(validator.parse(new java.io.StringReader(csv)));
		}
		assertEquals(120, all.size());
		assertEquals(120, all.stream().map(SeedRow::externalId).distinct().count());
		assertEquals(9, all.stream().filter(SeedRow::csvVerified).count());
		assertFalse(validator.isComplete(all.stream().filter(r -> r.name().equals("Alzarri Joseph")).findFirst().orElseThrow()));
		assertFalse(validator.isComplete(all.stream().filter(r -> r.name().equals("Mehidy Hasan Miraz")).findFirst().orElseThrow()));
	}

	@Test
	void rejectsKnownStatInconsistencies() throws IOException {
		String csv = """
external_id,name,country,role,era,matches,runs,batting_average,strike_rate,hundreds,highest_score,highest_score_not_out,wickets,bowling_average,economy,catches,source_url,stats_as_of,verified
test-player-india,Test Player,India,BATTER,2020S,10,50,5.00,50.00,1,100,false,0,,,1,https://example.com,2026-12-30,true
""";
		assertThrows(IllegalArgumentException.class,
				() -> validator.parse(new java.io.StringReader(csv.replace(",100,false,", ",51,false,"))));
	}

	@Test
	void ratingThresholdsAndLowerIsBetterRegistry() {
		assertEquals(85, StatRegistry.LEGEND_THRESHOLD);
		assertEquals(78, StatRegistry.EPIC_THRESHOLD);
		assertEquals(70, StatRegistry.RARE_THRESHOLD);
		assertTrue(StatRegistry.isLowerIsBetter("economy"));
		assertFalse(StatRegistry.isLowerIsBetter("runs"));
	}

	@Test
	void rejectsVerifiedTrueRowWithMissingRequiredStats() {
		String csv = """
external_id,name,country,role,era,matches,runs,batting_average,strike_rate,hundreds,highest_score,highest_score_not_out,wickets,bowling_average,economy,catches,source_url,stats_as_of,verified
test-player-india,Test Player,India,BATTER,2020S,10,50,5.00,50.00,1,50,false,0,,,,https://example.com,2026-12-30,true
""";
		assertThrows(IllegalArgumentException.class,
				() -> validator.parse(new java.io.StringReader(csv)));
	}

	@Test
	void diffReportTracksNewAndChangedIdsWithoutDeleting() {
		SeedDiff diff = SeedDiff.builder()
				.inserted("new-player-india")
				.updated("changed-player-india")
				.unchanged()
				.build();
		assertEquals(1, diff.inserted());
		assertEquals(1, diff.updated());
		assertEquals(1, diff.unchanged());
		assertEquals(0, diff.skipped());
		assertEquals(2, diff.changedExternalIds().size());
	}
}
