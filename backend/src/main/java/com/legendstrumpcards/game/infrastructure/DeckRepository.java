package com.legendstrumpcards.game.infrastructure;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.legendstrumpcards.game.domain.Deck;

public interface DeckRepository extends JpaRepository<Deck,Long> {
	Optional<Deck> findByCodeAndActiveTrue(String code);
	boolean existsByCode(String code);
}
