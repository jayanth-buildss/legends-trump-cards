package com.legendstrumpcards.room.infrastructure;

import java.util.List;
import java.util.UUID;

import com.legendstrumpcards.room.domain.RoomPlayerRow;
import com.legendstrumpcards.room.domain.RoomRow;

public interface RoomRepository {
	void insertRoom(RoomRow room, Long deckId);
	void insertPlayer(UUID playerId, UUID roomId, String displayName, String role, String tokenHash);
	RoomRow findByCode(String roomCode);
	RoomRow findByCodeForUpdate(String roomCode);
	RoomPlayerRow findPlayerByToken(String roomCode, String tokenHash);
	RoomPlayerRow findHost(UUID roomId);
	RoomPlayerRow findGuest(UUID roomId);
	List<RoomPlayerRow> findPlayers(UUID roomId);
	void setPlayerConnected(UUID playerId);
	void setReady(UUID roomId);
	void setStatusAndGame(UUID roomId, String status, UUID gameId);
	void setStatus(UUID roomId, String status);
	void touch(UUID roomId);
	boolean roomCodeExists(String roomCode);
}
