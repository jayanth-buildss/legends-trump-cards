package com.legendstrumpcards.seed.domain;

import java.util.ArrayList;
import java.util.List;

public record SeedDiff(int inserted, int updated, int unchanged, int skipped,
		List<String> changedExternalIds) {
	public static Builder builder() { return new Builder(); }
	public static class Builder {
		private int inserted, updated, unchanged, skipped;
		private final List<String> changed = new ArrayList<>();
		public Builder inserted(String id) { inserted++; changed.add("INSERT " + id); return this; }
		public Builder updated(String id) { updated++; changed.add("UPDATE " + id); return this; }
		public Builder unchanged() { unchanged++; return this; }
		public Builder skipped(String id) { skipped++; changed.add("SKIP " + id); return this; }
		public SeedDiff build() { return new SeedDiff(inserted, updated, unchanged, skipped, changed); }
	}
}
