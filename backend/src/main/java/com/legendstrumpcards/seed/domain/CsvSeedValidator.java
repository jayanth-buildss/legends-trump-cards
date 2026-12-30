package com.legendstrumpcards.seed.domain;

import java.io.IOException;
import java.io.Reader;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

@Component
public class CsvSeedValidator {
	private static final Set<String> REQUIRED = Set.of(
			"name","country","role","era","matches","runs","batting_average",
			"strike_rate","hundreds","highest_score","wickets","catches","source_url","stats_as_of","verified");

	public List<SeedRow> parse(Reader reader) throws IOException {
		List<SeedRow> rows = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		try (CSVParser parser = CSVFormat.RFC4180.builder()
				.setHeader()
				.setSkipHeaderRecord(true)
				.setTrim(true)
				.get()
				.parse(reader)) {
			Set<String> missingHeaders = new HashSet<>(REQUIRED);
			missingHeaders.removeAll(parser.getHeaderNames());
			if (!missingHeaders.isEmpty()) throw new IllegalArgumentException("Missing CSV headers: " + missingHeaders);
			for (CSVRecord record : parser) {
				int line = (int) record.getRecordNumber();
				try {
					String name = record.get("name").trim();
					String country = record.get("country").trim();
					String externalId = record.isMapped("external_id") && !record.get("external_id").trim().isEmpty()
							? record.get("external_id").trim()
							: externalId(name, country);
					if (!seen.add(externalId)) throw new IllegalArgumentException("Duplicate external_id: " + externalId);
					String role = record.get("role").trim();
					String era = record.get("era").trim();
					allowed(role, Set.of("BATTER","BOWLER","ALL_ROUNDER","WICKETKEEPER_BATTER"), "role");
					allowed(era, Set.of("2000S","2010S","2020S","CULT_HERO","RISING_STAR"), "era");
					String source = record.get("source_url").trim();
					LocalDate asOf = LocalDate.parse(record.get("stats_as_of").trim());
					if (source.isBlank()) throw new IllegalArgumentException("source_url is required");

					int matches = integer(record, "matches"), runs = integer(record, "runs");
					int hundreds = integer(record, "hundreds"), highest = integer(record, "highest_score");
					int wickets = integer(record, "wickets");
					Integer catches = integerNullable(record, "catches");
					if (matches < 0 || runs < 0 || hundreds < 0 || highest < 0 || wickets < 0 || (catches != null && catches < 0))
						throw new IllegalArgumentException("Stats must be non-negative");
					if (highest > runs) throw new IllegalArgumentException("highest_score cannot exceed runs");
					if ((long) hundreds * 100 > runs) throw new IllegalArgumentException("hundreds*100 cannot exceed runs");
					if (record.isSet("highest_score_not_out") && record.get("highest_score_not_out").isBlank())
						throw new IllegalArgumentException("highest_score_not_out is required");

					SeedRow row = new SeedRow(externalId, name, country, role, era,
							matches, runs, decimal(record, "batting_average"), decimal(record, "strike_rate"),
							hundreds, highest, booleanValue(record, "highest_score_not_out"),
							wickets, decimal(record, "bowling_average"), decimal(record, "economy"),
							catches, source, asOf, booleanValue(record, "verified"));
					if (wickets == 0 && (row.bowlingAverage() != null || row.economy() != null)) {
						throw new IllegalArgumentException("bowling_average/economy must be blank when wickets=0");
					}
					if (row.csvVerified() && !isComplete(row)) {
						throw new IllegalArgumentException("verified=true row is incomplete");
					}
					rows.add(row);
				} catch (RuntimeException e) {
					throw new IllegalArgumentException("CSV line " + line + ": " + e.getMessage(), e);
				}
			}
		}
		return rows;
	}

	public boolean isComplete(SeedRow r) {
		boolean core = r.sourceUrl() != null && r.statsAsOf() != null
				&& r.battingAverage() != null && r.strikeRate() != null
				&& r.catches() != null;
		boolean bowling = r.role().equals("BATTER") || r.role().equals("WICKETKEEPER_BATTER")
				|| r.wickets() == 0
				|| (r.bowlingAverage() != null && r.economy() != null);
		boolean knownIncomplete = r.name().equalsIgnoreCase("Alzarri Joseph")
				|| r.name().equalsIgnoreCase("Mehidy Hasan Miraz");
		return core && bowling && !knownIncomplete;
	}

	public static String externalId(String name, String country) {
		String raw = (name + "-" + country).toLowerCase(Locale.ROOT);
		return raw.replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
	}
	private static void allowed(String value, Set<String> allowed, String field) {
		if (!allowed.contains(value)) throw new IllegalArgumentException("Invalid " + field + ": " + value);
	}
	private static int integer(CSVRecord r, String h) { return Integer.parseInt(r.get(h).trim()); }
	private static Integer integerNullable(CSVRecord r, String h) {
		String v = r.get(h).trim();
		return v.isEmpty() ? null : Integer.valueOf(v);
	}
	private static java.math.BigDecimal decimal(CSVRecord r, String h) {
		String v = r.get(h).trim();
		return v.isEmpty() ? null : StatRegistry.decimal(v);
	}
	private static boolean booleanValue(CSVRecord r, String h) {
		String v = r.get(h).trim();
		if (v.isEmpty()) return false;
		return Boolean.parseBoolean(v);
	}
}
