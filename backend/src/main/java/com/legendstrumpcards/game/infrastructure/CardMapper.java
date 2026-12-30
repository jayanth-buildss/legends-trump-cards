package com.legendstrumpcards.game.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.stereotype.Component;

import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.domain.GameCard;
import com.legendstrumpcards.legend.Legend;
import com.legendstrumpcards.legend.LegendStats;

@Component
public class CardMapper {

	public CardDto map(GameCard gameCard) {
		Legend legend = gameCard.getLegend();
		LegendStats stats = legend.getStats();
		return new CardDto(
				legend.getId(), legend.getName(), legend.getCountry(), legend.getRole(),
				legend.getRarity().name(), legend.getEra().getValue(),
				stats == null ? null : stats.getMatches(), stats == null ? null : stats.getRuns(),
				stats == null ? null : stats.getBattingAverage(), stats == null ? null : stats.getStrikeRate(),
				stats == null ? null : stats.getHundreds(), stats == null ? null : stats.getHighestScore(),
				stats == null ? null : stats.isHighestScoreNotOut(),
				stats == null ? null : stats.getWickets(), stats == null ? null : stats.getBowlingAverage(),
				stats == null ? null : stats.getEconomy(), stats == null ? null : stats.getCatches(),
				stats == null ? null : stats.getBattingRating(), stats == null ? null : stats.getBowlingRating(),
				stats == null ? null : stats.getFieldingRating(), stats == null ? null : stats.getExperienceRating(),
				stats == null ? null : stats.getOverallRating());
	}

	public CardDto map(ResultSet rs) throws SQLException {
		return new CardDto(
				rs.getLong("id"),
				rs.getString("name"),
				rs.getString("country"),
				rs.getString("role"),
				rs.getString("rarity"),
				rs.getString("era"),
				rs.getInt("matches"),
				rs.getInt("runs"),
				rs.getBigDecimal("batting_average"),
				rs.getBigDecimal("strike_rate"),
				rs.getInt("hundreds"),
				rs.getInt("highest_score"),
				rs.getBoolean("highest_score_not_out"),
				rs.getInt("wickets"),
				rs.getBigDecimal("bowling_average"),
				rs.getBigDecimal("economy"),
				rs.getInt("catches"),
				getNullableInt(rs, "batting_rating"),
				getNullableInt(rs, "bowling_rating"),
				getNullableInt(rs, "fielding_rating"),
				getNullableInt(rs, "experience_rating"),
				getNullableInt(rs, "overall_rating"));
	}

	private Integer getNullableInt(ResultSet rs, String column) throws SQLException {
		int value = rs.getInt(column);
		return rs.wasNull() ? null : value;
	}
}
