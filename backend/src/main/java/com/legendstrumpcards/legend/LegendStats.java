package com.legendstrumpcards.legend;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "legend_stats")
public class LegendStats {

	@Id
	@Column(name = "legend_id")
	private Long legendId;

	@OneToOne(fetch = FetchType.LAZY)
	@MapsId
	@JoinColumn(name = "legend_id")
	private Legend legend;

	@Column(nullable = false)
	private Integer matches;

	@Column(nullable = false)
	private Integer runs;

	@Column(name = "batting_average", nullable = false)
	private BigDecimal battingAverage;

	@Column(name = "strike_rate", nullable = false)
	private BigDecimal strikeRate;

	@Column(nullable = false)
	private Integer hundreds;

	@Column(name = "highest_score", nullable = false)
	private Integer highestScore;

	@Column(nullable = false)
	private Integer wickets;

	@Column(name = "bowling_average")
	private BigDecimal bowlingAverage;

	private BigDecimal economy;

	@Column(nullable = false)
	private Integer catches;

	@Column(name = "batting_rating", nullable = false)
	private Integer battingRating;

	@Column(name = "bowling_rating", nullable = false)
	private Integer bowlingRating;

	@Column(name = "fielding_rating", nullable = false)
	private Integer fieldingRating;

	@Column(name = "experience_rating", nullable = false)
	private Integer experienceRating;

	@Column(name = "overall_rating", nullable = false)
	private Integer overallRating;

	protected LegendStats() {
	}

	public LegendStats(Legend legend, Integer matches, Integer runs, BigDecimal battingAverage,
			BigDecimal strikeRate, Integer hundreds, Integer highestScore, Integer wickets,
			BigDecimal bowlingAverage, BigDecimal economy, Integer catches, Integer battingRating,
			Integer bowlingRating, Integer fieldingRating, Integer experienceRating, Integer overallRating) {
		this.legend = legend;
		this.matches = matches;
		this.runs = runs;
		this.battingAverage = battingAverage;
		this.strikeRate = strikeRate;
		this.hundreds = hundreds;
		this.highestScore = highestScore;
		this.wickets = wickets;
		this.bowlingAverage = bowlingAverage;
		this.economy = economy;
		this.catches = catches;
		this.battingRating = battingRating;
		this.bowlingRating = bowlingRating;
		this.fieldingRating = fieldingRating;
		this.experienceRating = experienceRating;
		this.overallRating = overallRating;
	}

	public Integer getMatches() { return matches; }
	public Integer getRuns() { return runs; }
	public BigDecimal getBattingAverage() { return battingAverage; }
	public BigDecimal getStrikeRate() { return strikeRate; }
	public Integer getHundreds() { return hundreds; }
	public Integer getHighestScore() { return highestScore; }
	public Integer getWickets() { return wickets; }
	public BigDecimal getBowlingAverage() { return bowlingAverage; }
	public BigDecimal getEconomy() { return economy; }
	public Integer getCatches() { return catches; }
	public Integer getBattingRating() { return battingRating; }
	public Integer getBowlingRating() { return bowlingRating; }
	public Integer getFieldingRating() { return fieldingRating; }
	public Integer getExperienceRating() { return experienceRating; }
	public Integer getOverallRating() { return overallRating; }
	public void setMatches(Integer matches) { this.matches = matches; }
}
