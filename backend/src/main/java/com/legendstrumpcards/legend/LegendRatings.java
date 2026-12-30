package com.legendstrumpcards.legend;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "legend_ratings")
public class LegendRatings {
	@Id
	@Column(name = "legend_id")
	private Long legendId;
	@OneToOne(fetch = FetchType.LAZY)
	@MapsId
	@JoinColumn(name = "legend_id")
	private Legend legend;
	@Column(name = "edition_code", nullable = false)
	private String editionCode;
	@Column(name = "formula_version", nullable = false)
	private String formulaVersion;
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

	protected LegendRatings() {}
	public LegendRatings(Legend legend, String editionCode, String formulaVersion, int batting, int bowling,
			int fielding, int experience, int overall) {
		this.legend = legend;
		this.editionCode = editionCode;
		this.formulaVersion = formulaVersion;
		this.battingRating = batting;
		this.bowlingRating = bowling;
		this.fieldingRating = fielding;
		this.experienceRating = experience;
		this.overallRating = overall;
	}
	public String getEditionCode() { return editionCode; }
	public String getFormulaVersion() { return formulaVersion; }
	public Integer getBattingRating() { return battingRating; }
	public Integer getBowlingRating() { return bowlingRating; }
	public Integer getFieldingRating() { return fieldingRating; }
	public Integer getExperienceRating() { return experienceRating; }
	public Integer getOverallRating() { return overallRating; }
}
