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

	@Column(name = "highest_score_not_out", nullable = false)
	private boolean highestScoreNotOut = false;

	@Column(nullable = false)
	private Integer wickets;

	@Column(name = "bowling_average")
	private BigDecimal bowlingAverage;

	private BigDecimal economy;

	@Column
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

	@Column(name = "formula_version", nullable = false)
	private String formulaVersion = "1.1";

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
	public boolean isHighestScoreNotOut() { return highestScoreNotOut; }
	public Integer getWickets() { return wickets; }
	public BigDecimal getBowlingAverage() { return bowlingAverage; }
	public BigDecimal getEconomy() { return economy; }
	public Integer getCatches() { return catches; }
	public Integer getBattingRating() { return battingRating; }
	public Integer getBowlingRating() { return bowlingRating; }
	public Integer getFieldingRating() { return fieldingRating; }
	public Integer getExperienceRating() { return experienceRating; }
	public Integer getOverallRating() { return overallRating; }
	public String getFormulaVersion() { return formulaVersion; }
	public void setFormulaVersion(String formulaVersion) { this.formulaVersion = formulaVersion; }
	public void setMatches(Integer matches) { this.matches = matches; }
	public void setRuns(Integer runs) { this.runs = runs; }
	public void setBattingAverage(BigDecimal battingAverage) { this.battingAverage = battingAverage; }
	public void setStrikeRate(BigDecimal strikeRate) { this.strikeRate = strikeRate; }
	public void setHundreds(Integer hundreds) { this.hundreds = hundreds; }
	public void setHighestScore(Integer highestScore) { this.highestScore = highestScore; }
	public void setHighestScoreNotOut(boolean highestScoreNotOut) { this.highestScoreNotOut = highestScoreNotOut; }
	public void setWickets(Integer wickets) { this.wickets = wickets; }
	public void setBowlingAverage(BigDecimal bowlingAverage) { this.bowlingAverage = bowlingAverage; }
	public void setEconomy(BigDecimal economy) { this.economy = economy; }
	public void setCatches(Integer catches) { this.catches = catches; }
	public void setBattingRating(Integer battingRating) { this.battingRating = battingRating; }
	public void setBowlingRating(Integer bowlingRating) { this.bowlingRating = bowlingRating; }
	public void setFieldingRating(Integer fieldingRating) { this.fieldingRating = fieldingRating; }
	public void setExperienceRating(Integer experienceRating) { this.experienceRating = experienceRating; }
	public void setOverallRating(Integer overallRating) { this.overallRating = overallRating; }
}
