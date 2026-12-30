package com.legendstrumpcards.legend.api;

import com.legendstrumpcards.legend.application.LegendService;
import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendEra;
import com.legendstrumpcards.legend.domain.Rarity;
import com.legendstrumpcards.legend.dto.LegendDetailDto;
import com.legendstrumpcards.legend.dto.LegendSummaryDto;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/legends")
public class LegendController {

	private final LegendService service;

	public LegendController(LegendService service) {
		this.service = service;
	}

	@GetMapping
	public Page<LegendSummaryDto> list(
			@RequestParam(required = false) String era,
			@RequestParam(required = false) String country,
			@RequestParam(required = false) String role,
			@RequestParam(required = false) Rarity rarity,
			@RequestParam(required = false) String search,
			@PageableDefault(size = 20, sort = "name") Pageable pageable) {
		LegendEra parsedEra = era == null ? null : LegendEra.fromValue(era);
		return service.findLegends(parsedEra, country, role, rarity, search, pageable);
	}

	@GetMapping("/{id}")
	public LegendDetailDto detail(@PathVariable Long id) {
		return service.findVerifiedById(id);
	}

}
