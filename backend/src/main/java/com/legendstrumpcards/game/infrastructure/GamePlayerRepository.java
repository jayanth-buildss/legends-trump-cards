package com.legendstrumpcards.game.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.legendstrumpcards.game.domain.GamePlayer;

public interface GamePlayerRepository extends JpaRepository<GamePlayer,UUID> {
	Optional<GamePlayer> findByGameIdAndPlayerType(UUID gameId,String playerType);
	@Query("select p from GamePlayer p where p.game.id=:gameId order by p.seatNumber")
	java.util.List<GamePlayer> findByGameId(@Param("gameId") UUID gameId);
}
