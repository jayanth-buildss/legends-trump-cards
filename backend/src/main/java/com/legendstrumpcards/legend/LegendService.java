package com.legendstrumpcards.legend;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class LegendService {

	private final LegendRepository repository;

	public LegendService(LegendRepository repository) {
		this.repository = repository;
	}

	public Page<LegendSummaryDto> findLegends(
			LegendEra era,
			String country,
			String role,
			Rarity rarity,
			String search,
			Pageable pageable) {
		Specification<Legend> specification = LegendSpecifications.verified()
				.and(LegendSpecifications.active())
				.and(LegendSpecifications.era(era))
				.and(LegendSpecifications.country(country))
				.and(LegendSpecifications.role(role))
				.and(LegendSpecifications.rarity(rarity))
				.and(LegendSpecifications.search(search));

		return repository.findAll(specification, pageable).map(LegendSummaryDto::from);
	}

	public LegendDetailDto findVerifiedById(Long id) {
		Legend legend = repository.findById(id)
				.filter(Legend::isVerified)
				.filter(Legend::isActive)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Legend not found: " + id));
		return LegendDetailDto.from(legend);
	}
}
