package com.legendstrumpcards.legend.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum LegendEra {
	ERA_2000S("2000S"),
	ERA_2010S("2010S"),
	ERA_2020S("2020S"),
	CULT_HERO("CULT_HERO"),
	RISING_STAR("RISING_STAR");

	private final String value;

	LegendEra(String value) {
		this.value = value;
	}

	@JsonValue
	public String getValue() {
		return value;
	}

	@JsonCreator
	public static LegendEra fromValue(String value) {
		if (value == null) {
			return null;
		}
		for (LegendEra era : values()) {
			if (era.value.equalsIgnoreCase(value)) {
				return era;
			}
		}
		throw new IllegalArgumentException("Unknown legend era: " + value);
	}
}
