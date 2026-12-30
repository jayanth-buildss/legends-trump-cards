package com.legendstrumpcards.legend.infrastructure;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendRatings;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LegendRatingsRepository extends JpaRepository<LegendRatings, Long> {}
