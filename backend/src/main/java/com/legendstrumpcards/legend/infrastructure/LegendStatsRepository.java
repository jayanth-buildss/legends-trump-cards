package com.legendstrumpcards.legend.infrastructure;

import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.domain.LegendStats;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LegendStatsRepository extends JpaRepository<LegendStats, Long> {
}
