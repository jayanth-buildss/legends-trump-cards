package com.legendstrumpcards.room.infrastructure;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class FixedWindowRateLimiter {
	private record Window(long startMillis, AtomicInteger count) {}
	private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

	public void check(String scope, String key, int limit) {
		long now = System.currentTimeMillis();
		long windowStart = now - (now % 60_000);
		String mapKey = scope + ":" + key;
		Window window = windows.compute(mapKey, (k, existing) -> {
			if (existing == null || existing.startMillis != windowStart) {
				return new Window(windowStart, new AtomicInteger());
			}
			return existing;
		});
		if (window.count.incrementAndGet() > limit) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded");
		}
	}
}
