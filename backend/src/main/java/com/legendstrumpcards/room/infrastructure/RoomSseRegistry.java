package com.legendstrumpcards.room.infrastructure;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class RoomSseRegistry {
	private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEmitter>> emitters =
			new ConcurrentHashMap<>();

	public SseEmitter subscribe(String roomCode) {
		SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
		emitters.computeIfAbsent(roomCode, key -> new CopyOnWriteArrayList<>()).add(emitter);
		emitter.onCompletion(() -> remove(roomCode, emitter));
		emitter.onTimeout(() -> remove(roomCode, emitter));
		return emitter;
	}

	public void publish(String roomCode, Object payload) {
		publishEvent(roomCode, "room_update", payload);
	}

	public void publishEvent(String roomCode, String eventName, Object payload) {
		CopyOnWriteArrayList<SseEmitter> list = emitters.get(roomCode);
		if (list == null) return;
		for (SseEmitter emitter : list) {
			try {
				emitter.send(SseEmitter.event().name(eventName).data(payload));
			} catch (IOException | IllegalStateException exception) {
				remove(roomCode, emitter);
			}
		}
	}

	private void remove(String roomCode, SseEmitter emitter) {
		CopyOnWriteArrayList<SseEmitter> list = emitters.get(roomCode);
		if (list != null) {
			list.remove(emitter);
			if (list.isEmpty()) emitters.remove(roomCode, list);
		}
	}
}
