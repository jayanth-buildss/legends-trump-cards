package com.legendstrumpcards.room.application;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RoomPresenceScheduler {
	private final RoomService roomService;

	public RoomPresenceScheduler(RoomService roomService) {
		this.roomService = roomService;
	}

	@Scheduled(fixedDelay = 15_000L)
	public void sweep() {
		roomService.sweepInactiveRooms(Instant.now());
	}
}
