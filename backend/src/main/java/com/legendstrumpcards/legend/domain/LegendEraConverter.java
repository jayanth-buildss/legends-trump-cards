package com.legendstrumpcards.legend.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class LegendEraConverter implements AttributeConverter<LegendEra, String> {

	@Override
	public String convertToDatabaseColumn(LegendEra era) {
		return era == null ? null : era.getValue();
	}

	@Override
	public LegendEra convertToEntityAttribute(String value) {
		return value == null ? null : LegendEra.fromValue(value);
	}
}
