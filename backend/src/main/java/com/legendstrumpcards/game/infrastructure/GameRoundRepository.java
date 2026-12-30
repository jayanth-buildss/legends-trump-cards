package com.legendstrumpcards.game.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.legendstrumpcards.game.domain.GameRound;

public interface GameRoundRepository extends JpaRepository<GameRound,Long> {
	Optional<GameRound> findByGameIdAndRoundNumber(UUID gameId,int roundNumber);
	Optional<GameRound> findByGameIdAndIdempotencyKey(UUID gameId,String idempotencyKey);
	@Query("select r from GameRound r where r.game.id=:gameId order by r.roundNumber desc")
	java.util.List<GameRound> findRoundsNewestFirst(@Param("gameId") UUID gameId);
	default Optional<GameRound> findLast(UUID gameId){return findRoundsNewestFirst(gameId).stream().findFirst();}
}
