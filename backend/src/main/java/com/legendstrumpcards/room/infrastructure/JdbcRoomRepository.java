package com.legendstrumpcards.room.infrastructure;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.room.domain.RoomPlayerRow;
import com.legendstrumpcards.room.domain.RoomRow;

@Repository
public class JdbcRoomRepository implements RoomRepository {
	private final JdbcTemplate jdbc;

	public JdbcRoomRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void insertRoom(RoomRow room, Long deckId) {
		jdbc.update("""
				INSERT INTO rooms (id, room_code, host_player_id, cards_each, deck_id, deck_code,
				                   status, game_id, difficulty, created_at, updated_at, expires_at)
				VALUES (?, ?, NULL, ?, ?, ?, 'WAITING', NULL, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?)
				""", room.id(), room.roomCode(), room.cardsEach(), deckId, room.deckCode(),
				room.difficulty(), Timestamp.from(room.expiresAt()));
	}

	@Override
	public void insertPlayer(UUID playerId, UUID roomId, String displayName, String role, String tokenHash) {
		boolean ready = "GUEST".equals(role);
		jdbc.update("""
				INSERT INTO room_players (id, room_id, display_name, guest_token_hash, role,
				                          connection_status, ready, joined_at, last_seen_at)
				VALUES (?, ?, ?, ?, ?, 'CONNECTED', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
				""", playerId, roomId, displayName, tokenHash, role, ready);
		jdbc.update("UPDATE rooms SET host_player_id = CASE WHEN ? = 'HOST' THEN ? ELSE host_player_id END,"
				+ " updated_at = CURRENT_TIMESTAMP WHERE id = ?", role, playerId, roomId);
	}

	@Override
	public RoomRow findByCode(String roomCode) {
		RoomRow room = jdbc.query("""
				SELECT r.id, r.room_code, r.host_player_id, r.cards_each, r.deck_code,
				       r.status, r.game_id, r.difficulty, r.created_at, r.updated_at, r.expires_at
				FROM rooms r WHERE r.room_code = ?
				""", rs -> rs.next() ? mapRoom(rs) : null, roomCode);
		if (room == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
		return room;
	}

	@Override
	public RoomRow findByCodeForUpdate(String roomCode) {
		RoomRow room = jdbc.query("""
				SELECT r.id, r.room_code, r.host_player_id, r.cards_each, r.deck_code,
				       r.status, r.game_id, r.difficulty, r.created_at, r.updated_at, r.expires_at
				FROM rooms r WHERE r.room_code = ? FOR UPDATE
				""", rs -> rs.next() ? mapRoom(rs) : null, roomCode);
		if (room == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
		return room;
	}

	@Override
	public RoomPlayerRow findPlayerByToken(String roomCode, String tokenHash) {
		RoomPlayerRow player = jdbc.query("""
				SELECT rp.id, rp.room_id, rp.display_name, rp.role, rp.ready,
				       rp.connection_status, rp.joined_at, rp.last_seen_at
				FROM room_players rp JOIN rooms r ON r.id = rp.room_id
				WHERE r.room_code = ? AND rp.guest_token_hash = ?
				""", rs -> rs.next() ? mapPlayer(rs) : null, roomCode, tokenHash);
		if (player == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Wrong guest token");
		return player;
	}

	@Override
	public RoomPlayerRow findHost(UUID roomId) {
		return findRole(roomId, "HOST");
	}

	@Override
	public RoomPlayerRow findGuest(UUID roomId) {
		return findRole(roomId, "GUEST");
	}

	private RoomPlayerRow findRole(UUID roomId, String role) {
		return jdbc.query("""
				SELECT id, room_id, display_name, role, ready, connection_status, joined_at, last_seen_at
				FROM room_players WHERE room_id = ? AND role = ? LIMIT 1
				""", rs -> rs.next() ? mapPlayer(rs) : null, roomId, role);
	}

	@Override
	public List<RoomPlayerRow> findPlayers(UUID roomId) {
		return jdbc.query("""
				SELECT id, room_id, display_name, role, ready, connection_status, joined_at, last_seen_at
				FROM room_players WHERE room_id = ? ORDER BY joined_at
				""", (rs, n) -> mapPlayer(rs), roomId);
	}

	@Override
	public void setPlayerConnected(UUID playerId) {
		jdbc.update("""
				UPDATE room_players SET connection_status = 'CONNECTED', last_seen_at = CURRENT_TIMESTAMP,
				       reconnected_at = CURRENT_TIMESTAMP WHERE id = ?
				""", playerId);
	}

	@Override
	public void setReady(UUID roomId) {
		jdbc.update("UPDATE room_players SET ready = TRUE WHERE room_id = ?", roomId);
		jdbc.update("UPDATE rooms SET status = 'READY', updated_at = CURRENT_TIMESTAMP WHERE id = ?", roomId);
	}

	@Override
	public void setStatusAndGame(UUID roomId, String status, UUID gameId) {
		jdbc.update("UPDATE rooms SET status = ?, game_id = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
				status, gameId, roomId);
	}

	@Override
	public void setStatus(UUID roomId, String status) {
		jdbc.update("UPDATE rooms SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", status, roomId);
	}

	@Override
	public void touch(UUID roomId) {
		jdbc.update("UPDATE rooms SET updated_at = CURRENT_TIMESTAMP WHERE id = ?", roomId);
	}

	@Override
	public boolean roomCodeExists(String roomCode) {
		return Boolean.TRUE.equals(jdbc.queryForObject(
				"SELECT EXISTS(SELECT 1 FROM rooms WHERE room_code = ?)", Boolean.class, roomCode));
	}

	private RoomRow mapRoom(java.sql.ResultSet rs) throws java.sql.SQLException {
		return new RoomRow(rs.getObject("id", UUID.class), rs.getString("room_code"),
				rs.getObject("host_player_id", UUID.class), rs.getInt("cards_each"),
				rs.getString("deck_code"), rs.getString("status"), rs.getObject("game_id", UUID.class),
				rs.getString("difficulty"), rs.getTimestamp("created_at").toInstant(),
				rs.getTimestamp("updated_at").toInstant(), rs.getTimestamp("expires_at").toInstant());
	}

	private RoomPlayerRow mapPlayer(java.sql.ResultSet rs) throws java.sql.SQLException {
		Timestamp lastSeen = rs.getTimestamp("last_seen_at");
		return new RoomPlayerRow(rs.getObject("id", UUID.class), rs.getObject("room_id", UUID.class),
				rs.getString("display_name"), rs.getString("role"), rs.getBoolean("ready"),
				rs.getString("connection_status"),
				rs.getTimestamp("joined_at").toInstant(),
				lastSeen == null ? null : lastSeen.toInstant());
	}
}
