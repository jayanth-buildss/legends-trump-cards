package com.legendstrumpcards.seed.infrastructure;

import com.legendstrumpcards.seed.domain.Edition;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EditionRepository extends JpaRepository<Edition, String> {}
