package com.legendstrumpcards.room.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.legendstrumpcards.game.dto.RoundPickRequest;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import com.legendstrumpcards.room.application.RoomService;
import com.legendstrumpcards.room.dto.CreateRoomRequest;
import com.legendstrumpcards.room.dto.CreateRoomResponse;
import com.legendstrumpcards.room.dto.JoinRoomRequest;
import com.legendstrumpcards.room.dto.JoinRoomResponse;
import com.legendstrumpcards.room.dto.RoomLobbyDto;
import com.legendstrumpcards.room.infrastructure.RoomSseRegistry;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {
	private final RoomService roomService;
	private final RoomSseRegistry sseRegistry;

	public RoomController(RoomService roomService, RoomSseRegistry sseRegistry) {
		this.roomService = roomService;
		this.sseRegistry = sseRegistry;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CreateRoomResponse create(@Valid @RequestBody CreateRoomRequest request,
			HttpServletRequest httpRequest) {
		return roomService.create(request, clientKey(httpRequest));
	}

	@PostMapping("/{roomCode}/join")
	public JoinRoomResponse join(@PathVariable String roomCode,
			@Valid @RequestBody JoinRoomRequest request,
			HttpServletRequest httpRequest) {
		return roomService.join(roomCode.toUpperCase(), request.displayName(), clientKey(httpRequest));
	}

	@GetMapping("/{roomCode}")
	public RoomLobbyDto lobby(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token) {
		return roomService.lobby(roomCode.toUpperCase(), token);
	}

	@PostMapping("/{roomCode}/reconnect")
	public RoomLobbyDto reconnect(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token) {
		return roomService.reconnect(roomCode.toUpperCase(), token);
	}

	@PostMapping("/{roomCode}/heartbeat")
	public RoomLobbyDto heartbeat(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token,
			HttpServletRequest httpRequest) {
		return roomService.heartbeat(roomCode.toUpperCase(), token, clientKey(httpRequest));
	}

	@PostMapping("/{roomCode}/leave")
	public RoomLobbyDto leave(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token,
			HttpServletRequest httpRequest) {
		return roomService.leave(roomCode.toUpperCase(), token, clientKey(httpRequest));
	}

	@PostMapping("/{roomCode}/start")
	public RoomLobbyDto start(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token) {
		return roomService.start(roomCode.toUpperCase(), token);
	}

	@PostMapping("/{roomCode}/rematch")
	public RoomLobbyDto rematch(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token) {
		return roomService.rematch(roomCode.toUpperCase(), token);
	}

	@PostMapping("/{roomCode}/games/{gameId}/rounds/{roundNumber}/pick")
	public RoundPickResponseDto pick(@PathVariable String roomCode,
			@PathVariable UUID gameId,
			@PathVariable int roundNumber,
			@RequestHeader("X-Guest-Token") String token,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@Valid @RequestBody RoundPickRequest request,
			HttpServletRequest httpRequest) {
		return roomService.pick(roomCode.toUpperCase(), gameId, roundNumber, token,
				idempotencyKey, request.stat(), clientKey(httpRequest));
	}

	@GetMapping(value = "/{roomCode}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter events(@PathVariable String roomCode,
			@RequestHeader("X-Guest-Token") String token,
			jakarta.servlet.http.HttpServletResponse response) {
		roomService.lobby(roomCode.toUpperCase(), token); // validates the token
		// Prevent reverse proxies (Railway/Nginx) from buffering SSE frames.
		response.setHeader("Cache-Control", "no-cache");
		response.setHeader("X-Accel-Buffering", "no");
		return sseRegistry.subscribe(roomCode.toUpperCase());
	}

	private String clientKey(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		return forwarded == null || forwarded.isBlank()
				? request.getRemoteAddr()
				: forwarded.split(",")[0].trim();
	}
}
