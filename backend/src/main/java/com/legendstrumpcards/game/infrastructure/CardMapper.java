package com.legendstrumpcards.game.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.stereotype.Component;

import com.legendstrumpcards.game.dto.CardDto;

@Component
public class CardMapper {

	public CardDto map(ResultSet rs) throws SQLException {
		return new CardDto(
				rs.getLong("id"),
				rs.getString("name"),
				rs.getString("country"),
				rs.getString("role"),
				rs.getString("rarity"),
				rs.getInt("matches"),
				rs.getInt("runs"),
				rs.getBigDecimal("batting_average"),
				rs.getBigDecimal("strike_rate"),
				rs.getInt("hundreds"),
				rs.getInt("highest_score"),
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
