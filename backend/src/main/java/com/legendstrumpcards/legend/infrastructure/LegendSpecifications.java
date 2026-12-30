package com.legendstrumpcards.legend.infrastructure;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendEra;
import com.legendstrumpcards.legend.domain.Rarity;

import org.springframework.data.jpa.domain.Specification;

public final class LegendSpecifications {

	private LegendSpecifications() {
	}

	public static Specification<Legend> verified() {
		return (root, query, criteriaBuilder) -> criteriaBuilder.isTrue(root.get("verified"));
	}

	public static Specification<Legend> active() {
		return (root, query, criteriaBuilder) -> criteriaBuilder.isTrue(root.get("active"));
	}

	public static Specification<Legend> era(LegendEra era) {
		return (root, query, criteriaBuilder) -> era == null ? null : criteriaBuilder.equal(root.get("era"), era);
	}

	public static Specification<Legend> country(String country) {
		return (root, query, criteriaBuilder) -> country == null || country.isBlank()
				? null
				: criteriaBuilder.equal(
						criteriaBuilder.lower(root.get("country")),
						country.trim().toLowerCase());
	}

	public static Specification<Legend> role(String role) {
		return (root, query, criteriaBuilder) -> role == null || role.isBlank()
				? null
				: criteriaBuilder.equal(
						criteriaBuilder.lower(root.get("role")),
						role.trim().toLowerCase());
	}

	public static Specification<Legend> rarity(Rarity rarity) {
		return (root, query, criteriaBuilder) -> rarity == null ? null : criteriaBuilder.equal(root.get("rarity"), rarity);
	}

	public static Specification<Legend> search(String search) {
		return (root, query, criteriaBuilder) -> search == null || search.isBlank()
				? null
				: criteriaBuilder.like(
						criteriaBuilder.lower(root.get("name")),
						"%" + search.trim().toLowerCase() + "%");
	}
}
