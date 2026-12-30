package com.legendstrumpcards.legend.application;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendEra;
import com.legendstrumpcards.legend.domain.Rarity;
import com.legendstrumpcards.legend.dto.LegendDetailDto;
import com.legendstrumpcards.legend.dto.LegendSummaryDto;
import com.legendstrumpcards.legend.infrastructure.LegendRepository;
import com.legendstrumpcards.legend.infrastructure.LegendSpecifications;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;

@Service
@Transactional(readOnly = true)
public class LegendService {

	private final LegendRepository repository;
	private final boolean includeUnverified;

	public LegendService(LegendRepository repository,
			@Value("${app.catalog.include-unverified:false}") boolean includeUnverified) {
		this.repository = repository;
		this.includeUnverified = includeUnverified;
	}

	public Page<LegendSummaryDto> findLegends(
			LegendEra era,
			String country,
			String role,
			Rarity rarity,
			String search,
			Pageable pageable) {
		Specification<Legend> specification = LegendSpecifications.active()
				.and(LegendSpecifications.era(era))
				.and(LegendSpecifications.country(country))
				.and(LegendSpecifications.role(role))
				.and(LegendSpecifications.rarity(rarity))
				.and(LegendSpecifications.search(search));
		if (!includeUnverified) {
			specification = specification.and(LegendSpecifications.verified());
		}

		return repository.findAll(specification, pageable).map(LegendSummaryDto::from);
	}

	public LegendDetailDto findVerifiedById(Long id) {
		Legend legend = repository.findById(id)
				.filter(Legend::isActive)
				.filter(candidate -> includeUnverified || candidate.isVerified())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Legend not found: " + id));
		return LegendDetailDto.from(legend);
	}
}
