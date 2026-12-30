package com.legendstrumpcards.legend;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LegendRepository extends JpaRepository<Legend, Long>, JpaSpecificationExecutor<Legend> {
	Optional<Legend> findByExternalId(String externalId);
}
