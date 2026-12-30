package com.legendstrumpcards.room.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.legendstrumpcards.room.domain.RoomPlayer;

public interface RoomPlayerRepository extends JpaRepository<RoomPlayer,UUID> {
	Optional<RoomPlayer> findByRoomIdAndGuestTokenHash(UUID roomId,String guestTokenHash);
	Optional<RoomPlayer> findFirstByRoomIdAndRole(UUID roomId,String role);
	List<RoomPlayer> findByRoomIdOrderByJoinedAtAsc(UUID roomId);
}
