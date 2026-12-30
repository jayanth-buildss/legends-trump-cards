package com.legendstrumpcards.legend.domain;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Convert;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "legends")
public class Legend {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(name = "external_id", nullable = false, length = 200)
	private String externalId;

	@Column(nullable = false, length = 80)
	private String country;

	@Column(nullable = false, length = 40)
	private String role;

	@Convert(converter = LegendEraConverter.class)
	@Column(nullable = false, length = 20)
	private LegendEra era;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Rarity rarity;

	@Column(name = "image_url")
	private String imageUrl;

	@Column(name = "source_url")
	private String sourceUrl;

	@Column(name = "stats_as_of")
	private LocalDate statsAsOf;

	@Column(nullable = false)
	private boolean verified;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	@OneToOne(mappedBy = "legend", fetch = FetchType.LAZY)
	private LegendStats stats;

	protected Legend() {
	}

	private static String slug(String value) {
		return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
	}

	public Legend(String name, String country, String role, LegendEra era, Rarity rarity,
			String imageUrl, String sourceUrl, LocalDate statsAsOf, boolean verified) {
		this.name = name;
		this.country = country;
		this.externalId = slug(name + "-" + country);
		this.role = role;
		this.era = era;
		this.rarity = rarity;
		this.imageUrl = imageUrl;
		this.sourceUrl = sourceUrl;
		this.statsAsOf = statsAsOf;
		this.verified = verified;
	}

	public Legend(String externalId, String name, String country, String role, LegendEra era, Rarity rarity,
			String imageUrl, String sourceUrl, LocalDate statsAsOf, boolean verified) {
		this(name, country, role, era, rarity, imageUrl, sourceUrl, statsAsOf, verified);
		this.externalId = externalId;
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getExternalId() { return externalId; }
	public void setExternalId(String externalId) { this.externalId = externalId; }
	public String getCountry() { return country; }
	public String getRole() { return role; }
	public LegendEra getEra() { return era; }
	public Rarity getRarity() { return rarity; }
	public String getImageUrl() { return imageUrl; }
	public String getSourceUrl() { return sourceUrl; }
	public LocalDate getStatsAsOf() { return statsAsOf; }
	public boolean isVerified() { return verified; }
	public boolean isActive() { return active; }
	public LegendStats getStats() { return stats; }
	public void setName(String name) { this.name = name; }
	public void setCountry(String country) { this.country = country; }
	public void setRole(String role) { this.role = role; }
	public void setEra(LegendEra era) { this.era = era; }
	public void setRarity(Rarity rarity) { this.rarity = rarity; }
	public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
	public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
	public void setStatsAsOf(LocalDate statsAsOf) { this.statsAsOf = statsAsOf; }
	public void setVerified(boolean verified) { this.verified = verified; }
	public void setActive(boolean active) { this.active = active; }
}
