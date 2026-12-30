package com.legendstrumpcards.game.infrastructure;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.legendstrumpcards.game.domain.DeckCard;
import com.legendstrumpcards.game.domain.DeckCardId;

public interface DeckCardRepository extends JpaRepository<DeckCard,DeckCardId> {
	@Query("select dc.legend.id from DeckCard dc where dc.deck.id=:deckId and dc.legend.verified=true and dc.legend.active=true and dc.legend.stats is not null")
	List<Long> findEligibleLegendIds(@Param("deckId") Long deckId);
}
