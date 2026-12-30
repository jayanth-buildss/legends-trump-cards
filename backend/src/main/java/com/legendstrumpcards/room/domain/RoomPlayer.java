package com.legendstrumpcards.room.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "room_players", uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "guest_token_hash"}))
public class RoomPlayer {
	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "room_id") private Room room;
	@Column(length = 80) private String displayName;
	@Column(name = "guest_token_hash", nullable = false, length = 128) private String guestTokenHash;
	@Column(nullable = false, length = 20) private String role;
	@Column(name = "connection_status", nullable = false, length = 20) private String connectionStatus = "CONNECTED";
	@Column(nullable = false) private boolean ready;
	@Column(name = "joined_at", nullable = false, updatable = false) private Instant joinedAt = Instant.now();
	@Column(name = "last_seen_at") private Instant lastSeenAt;
	@Column(name = "reconnected_at") private Instant reconnectedAt;

	protected RoomPlayer() {}

	public RoomPlayer(UUID id, Room room, String displayName, String guestTokenHash, String role, boolean ready) {
		this.id = id;
		this.room = room;
		this.displayName = displayName;
		this.guestTokenHash = guestTokenHash;
		this.role = role;
		this.ready = ready;
		this.lastSeenAt = Instant.now();
	}

	public UUID getId() { return id; }
	public Room getRoom() { return room; }
	public String getDisplayName() { return displayName; }
	public String getGuestTokenHash() { return guestTokenHash; }
	public String getRole() { return role; }
	public String getConnectionStatus() { return connectionStatus; }
	public boolean isReady() { return ready; }
	public Instant getJoinedAt() { return joinedAt; }
	public Instant getLastSeenAt() { return lastSeenAt; }

	public void setReady(boolean r) { ready = r; }
	public void setConnected() {
		boolean wasDisconnected = "DISCONNECTED".equals(connectionStatus);
		connectionStatus = "CONNECTED";
		Instant now = Instant.now();
		lastSeenAt = now;
		if (wasDisconnected) reconnectedAt = now;
	}
	public void heartbeat() {
		connectionStatus = "CONNECTED";
		lastSeenAt = Instant.now();
	}
	public void setDisconnected() {
		connectionStatus = "DISCONNECTED";
	}
	public void setLeft() {
		connectionStatus = "LEFT";
		lastSeenAt = Instant.now();
	}
}
