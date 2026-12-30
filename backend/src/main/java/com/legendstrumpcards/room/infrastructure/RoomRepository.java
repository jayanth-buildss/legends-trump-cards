package com.legendstrumpcards.room.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.legendstrumpcards.room.domain.Room;
import jakarta.persistence.LockModeType;

public interface RoomRepository extends JpaRepository<Room,UUID> {
	Optional<Room> findByRoomCode(String roomCode);
	boolean existsByRoomCode(String roomCode);
	List<Room> findByStatusIn(List<String> statuses);
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from Room r where r.roomCode=:roomCode")
	Optional<Room> findByRoomCodeForUpdate(@Param("roomCode") String roomCode);
}
