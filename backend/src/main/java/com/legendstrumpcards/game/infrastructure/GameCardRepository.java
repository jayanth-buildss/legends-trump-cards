package com.legendstrumpcards.game.infrastructure;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.legendstrumpcards.game.domain.GameCard;

public interface GameCardRepository extends JpaRepository<GameCard,Long> {
	@Query("select c from GameCard c join fetch c.legend l left join fetch l.stats where c.game.id=:gameId and c.player.id=:playerId and c.inTiePot=false order by c.deckPosition")
	List<GameCard> findActiveByPlayer(@Param("gameId") java.util.UUID gameId,@Param("playerId") java.util.UUID playerId);

	default Optional<GameCard> findTopCard(java.util.UUID gameId,java.util.UUID playerId){
		return findActiveByPlayer(gameId,playerId).stream().findFirst();
	}
	long countByGameIdAndPlayerIdAndInTiePotFalse(java.util.UUID gameId,java.util.UUID playerId);
	@Query("select coalesce(max(c.deckPosition),-1) from GameCard c where c.game.id=:gameId and c.player.id=:playerId and c.inTiePot=false")
	int findMaxPosition(@Param("gameId") java.util.UUID gameId,@Param("playerId") java.util.UUID playerId);
	@Query("select c from GameCard c where c.game.id=:gameId and c.inTiePot=true order by c.id")
	List<GameCard> findTiePotCards(@Param("gameId") java.util.UUID gameId);
}
