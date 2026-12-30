package com.legendstrumpcards.seed.application;

import com.legendstrumpcards.seed.domain.CsvSeedValidator;
import com.legendstrumpcards.seed.domain.Edition;
import com.legendstrumpcards.seed.domain.SeedDiff;
import com.legendstrumpcards.seed.domain.SeedRow;
import com.legendstrumpcards.seed.domain.StatRegistry;
import com.legendstrumpcards.seed.infrastructure.EditionRepository;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.legendstrumpcards.game.domain.Deck;
import com.legendstrumpcards.game.domain.DeckCard;
import com.legendstrumpcards.game.infrastructure.DeckCardRepository;
import com.legendstrumpcards.game.infrastructure.DeckRepository;
import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendEra;
import com.legendstrumpcards.legend.domain.LegendRatings;
import com.legendstrumpcards.legend.infrastructure.LegendRatingsRepository;
import com.legendstrumpcards.legend.infrastructure.LegendRepository;
import com.legendstrumpcards.legend.domain.LegendStats;
import com.legendstrumpcards.legend.infrastructure.LegendStatsRepository;
import com.legendstrumpcards.legend.domain.Rarity;

@Component
public class SeedImportService {
	public static final String EDITION = "2026_ODI_V1";
	private static final List<String> FILES = List.of(
			"data/seed/legend-core-60.csv",
			"data/seed/era-stars-60.csv");

	private final CsvSeedValidator validator;
	private final LegendRepository legendRepository;
	private final LegendStatsRepository statsRepository;
	private final LegendRatingsRepository ratingsRepository;
	private final DeckRepository deckRepository;
	private final DeckCardRepository deckCardRepository;
	private final EditionRepository editionRepository;
	private final JdbcTemplate jdbcTemplate;

	public SeedImportService(CsvSeedValidator validator, LegendRepository legendRepository,
			LegendStatsRepository statsRepository, LegendRatingsRepository ratingsRepository,
			DeckRepository deckRepository, DeckCardRepository deckCardRepository,
			EditionRepository editionRepository, JdbcTemplate jdbcTemplate) {
		this.validator = validator;
		this.legendRepository = legendRepository;
		this.statsRepository = statsRepository;
		this.ratingsRepository = ratingsRepository;
		this.deckRepository = deckRepository;
		this.deckCardRepository = deckCardRepository;
		this.editionRepository = editionRepository;
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<SeedRow> validateResource(String classpath) throws IOException {
		try (InputStream input = new ClassPathResource(classpath).getInputStream()) {
			return validator.parse(new StringReader(new String(input.readAllBytes(), StandardCharsets.UTF_8)));
		}
	}

	public SeedDiff dryRun() throws IOException {
		return importAll(true);
	}

	@Transactional
	public SeedDiff importAll() throws IOException {
		return importAll(false);
	}

	@Transactional
	public SeedDiff importAll(boolean dryRun) throws IOException {
		acquireAdvisoryLock(dryRun ? 61012027L : 61012026L);
		if (!dryRun) editionRepository.save(new Edition(EDITION, "2026 ODI Edition", "1.1"));

		SeedDiff.Builder diff = SeedDiff.builder();
		int order = 0;
		List<SeedRow> all = new ArrayList<>();
		for (String file : FILES) {
			byte[] bytes = new ClassPathResource(file).getContentAsByteArray();
			String sha = sha256(bytes);
			List<SeedRow> rows = validator.parse(new StringReader(new String(bytes, StandardCharsets.UTF_8)));
			all.addAll(rows);
			if (!dryRun && alreadyImported(file, sha)) {
				diff.skipped(file);
				continue;
			}

			for (SeedRow row : rows) {
				if (dryRun) {
					diff.unchanged();
					continue;
				}
				upsert(row);
				diff.updated(row.externalId());
				order++;
			}
			recordAudit(file, sha, dryRun ? "DRY_RUN" : "SUCCESS", rows.size(), diff.build());
		}

		if (!dryRun) seedDecks(all);
		return diff.build();
	}

	private void upsert(SeedRow r) {
		LegendEra era = LegendEra.fromValue(r.era());
		boolean verified = r.csvVerified() && validator.isComplete(r);
		int overall = StatRegistry.overallRating(r);
		Rarity rarity = Rarity.valueOf(StatRegistry.rarity(overall));

		Legend legend = legendRepository.findByExternalId(r.externalId()).orElse(null);
		if (legend == null) {
			legend = new Legend(r.externalId(), r.name(), r.country(), r.role(), era, rarity, null,
					r.sourceUrl(), r.statsAsOf(), verified);
		}
		legend.setName(r.name());
		legend.setCountry(r.country());
		legend.setRole(r.role());
		legend.setEra(era);
		legend.setRarity(rarity);
		legend.setSourceUrl(r.sourceUrl());
		legend.setStatsAsOf(r.statsAsOf());
		legend.setVerified(verified);
		legend.setActive(true);
		final Legend savedLegend = legendRepository.save(legend);

		LegendStats stats = statsRepository.findById(savedLegend.getId()).orElseGet(() -> new LegendStats(
				savedLegend, r.matches(), r.runs(), r.battingAverage(), r.strikeRate(), r.hundreds(),
				r.highestScore(), r.wickets(), r.bowlingAverage(), r.economy(), r.catches(), overall));
		stats.setMatches(r.matches()); stats.setRuns(r.runs()); stats.setBattingAverage(r.battingAverage());
		stats.setStrikeRate(r.strikeRate()); stats.setHundreds(r.hundreds()); stats.setHighestScore(r.highestScore());
		stats.setHighestScoreNotOut(r.highestScoreNotOut());
		stats.setWickets(r.wickets()); stats.setBowlingAverage(r.bowlingAverage()); stats.setEconomy(r.economy());
		stats.setCatches(r.catches());
		stats.setOverallRating(overall);
		stats.setFormulaVersion(StatRegistry.FORMULA_VERSION);
		statsRepository.save(stats);
		ratingsRepository.save(new LegendRatings(savedLegend, EDITION, StatRegistry.FORMULA_VERSION, overall));
	}

	private void seedDecks(List<SeedRow> all) {
		Deck legends = ensureDeck("LEGENDS", "Legends", "Unified 2026 ODI Edition legends deck");
		metadata("LEGENDS", null);
		for (int i = 0; i < all.size(); i++) {
			Legend legend = legendRepository.findByExternalId(all.get(i).externalId()).orElseThrow();
			deckCardRepository.save(new DeckCard(legends, legend, i));
		}
	}

	private Deck ensureDeck(String code, String name, String description) {
		Deck deck = deckRepository.findByCodeAndActiveTrue(code).orElseGet(() -> new Deck(code, name, description, true));
		deck.setDescription(description);
		deck.setActive(true);
		return deckRepository.save(deck);
	}

	private void metadata(String deckCode, String file) {
		String sha = null;
		if (file != null) {
			try { sha = sha256(new ClassPathResource(file).getContentAsByteArray()); }
			catch (IOException e) { throw new IllegalStateException(e); }
		}
		jdbcTemplate.update("""
			INSERT INTO deck_seed_metadata(deck_code,edition_code,csv_file,sha256,updated_at)
			VALUES (?,?,?,?,CURRENT_TIMESTAMP)
			ON CONFLICT (deck_code) DO UPDATE SET edition_code=EXCLUDED.edition_code,
				csv_file=EXCLUDED.csv_file, sha256=EXCLUDED.sha256, updated_at=CURRENT_TIMESTAMP
			""", deckCode, EDITION, file, sha);
	}

	private boolean alreadyImported(String file, String sha) {
		Integer staleFormulaCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM legend_stats WHERE formula_version <> ?",
				Integer.class, StatRegistry.FORMULA_VERSION);
		if (staleFormulaCount != null && staleFormulaCount > 0) {
			return false;
		}
		Integer count = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM import_audit WHERE edition_code=? AND file_name=? AND sha256=? AND status='SUCCESS'",
				Integer.class, EDITION, file, sha);
		return count != null && count > 0;
	}

	private void recordAudit(String file, String sha, String status, int rowsSeen, SeedDiff diff) {
		jdbcTemplate.update("""
				INSERT INTO import_audit
				(edition_code,file_name,sha256,status,rows_seen,rows_inserted,rows_updated,rows_unchanged,diff_json,started_at,finished_at)
				VALUES (?,?,?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP)
				ON CONFLICT (edition_code,file_name,sha256) DO NOTHING
				""", EDITION, file, sha, status, rowsSeen,
				diff.inserted(), diff.updated(), diff.unchanged(), String.join("; ", diff.changedExternalIds()),
				Timestamp.from(Instant.now()));
	}

	private void acquireAdvisoryLock(long lockKey) {
		String product = jdbcTemplate.execute((java.sql.Connection conn) -> conn.getMetaData().getDatabaseProductName());
		if (product != null && product.toLowerCase().contains("postgresql")) {
			jdbcTemplate.execute("SELECT pg_advisory_xact_lock(" + lockKey + ")");
		}
	}

	private static String sha256(byte[] bytes) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			StringBuilder out = new StringBuilder();
			for (byte b : digest.digest(bytes)) out.append(String.format("%02x", b));
			return out.toString();
		} catch (Exception e) { throw new IllegalStateException(e); }
	}
}
