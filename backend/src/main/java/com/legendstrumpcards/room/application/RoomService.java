package com.legendstrumpcards.room.application;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.application.DeckEligibilityService;
import com.legendstrumpcards.game.domain.Deck;
import com.legendstrumpcards.game.domain.Game;
import com.legendstrumpcards.game.domain.GameCard;
import com.legendstrumpcards.game.domain.GamePlayer;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import com.legendstrumpcards.game.infrastructure.CardMapper;
import com.legendstrumpcards.game.infrastructure.DeckRepository;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GamePlayerRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;
import com.legendstrumpcards.legend.domain.Legend;
import com.legendstrumpcards.legend.infrastructure.LegendRepository;
import com.legendstrumpcards.room.domain.Room;
import com.legendstrumpcards.room.domain.RoomPlayer;
import com.legendstrumpcards.room.dto.*;
import com.legendstrumpcards.room.infrastructure.*;

@Service
public class RoomService {
	private static final Logger log = LoggerFactory.getLogger(RoomService.class);
	public static final Duration DISCONNECT_GRACE = Duration.ofSeconds(35);
	public static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(90);

	private final RoomRepository roomRepository;
	private final RoomPlayerRepository roomPlayerRepository;
	private final DeckRepository deckRepository;
	private final GameRepository gameRepository;
	private final GamePlayerRepository gamePlayerRepository;
	private final GameCardRepository gameCardRepository;
	private final LegendRepository legendRepository;
	private final GameRoundRepository roundRepository;
	private final CardMapper cardMapper;
	private final GuestTokenHasher tokenHasher;
	private final FixedWindowRateLimiter rateLimiter;
	private final RoomSseRegistry sseRegistry;
	private final RoomRoundService roundService;
	private final DeckEligibilityService eligibilityService;

	public RoomService(RoomRepository roomRepository, RoomPlayerRepository roomPlayerRepository,
			DeckRepository deckRepository,
			GameRepository gameRepository, GamePlayerRepository gamePlayerRepository,
			GameCardRepository gameCardRepository, LegendRepository legendRepository,
			GameRoundRepository roundRepository, CardMapper cardMapper,
			GuestTokenHasher tokenHasher, FixedWindowRateLimiter rateLimiter,
			RoomSseRegistry sseRegistry, RoomRoundService roundService,
			DeckEligibilityService eligibilityService) {
		this.roomRepository = roomRepository;
		this.roomPlayerRepository = roomPlayerRepository;
		this.deckRepository = deckRepository;
		this.gameRepository = gameRepository;
		this.gamePlayerRepository = gamePlayerRepository;
		this.gameCardRepository = gameCardRepository;
		this.legendRepository = legendRepository;
		this.roundRepository = roundRepository;
		this.cardMapper = cardMapper;
		this.tokenHasher = tokenHasher;
		this.rateLimiter = rateLimiter;
		this.sseRegistry = sseRegistry;
		this.roundService = roundService;
		this.eligibilityService = eligibilityService;
	}

	@Transactional
	public CreateRoomResponse create(CreateRoomRequest request, String rateKey) {
		rateLimiter.check("create", rateKey, 10);
		if (request.cardsEach() == null || !List.of(5, 10, 15, 25, 50).contains(request.cardsEach())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cardsEach must be 5, 10, 15, 25, or 50");
		}
		String deckCode = (request.deckCode() == null || request.deckCode().isBlank()) ? "LEGENDS" : request.deckCode().trim();
		Deck deck = deckRepository.findByCodeAndActiveTrue(deckCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deck not found: " + deckCode));
		eligibilityService.validateAvailableCards(deck.getCode(), deck.getId(), request.cardsEach());
		String code;
		do code = generateCode(); while (roomRepository.existsByRoomCode(code));
		UUID roomId = UUID.randomUUID();
		UUID hostId = UUID.randomUUID();
		String token = tokenHasher.newToken();
		Room room = new Room(roomId, code, request.cardsEach(), deck, deckCode, "MEDIUM", Instant.now().plusSeconds(86400));
		roomRepository.save(room);
		RoomPlayer host = new RoomPlayer(hostId, room, request.hostDisplayName().trim(), tokenHasher.hash(token), "HOST", false);
		roomPlayerRepository.save(host);
		room.setHostPlayer(host);
		roomRepository.save(room);
		log.info("Room created code={} cardsEach={} deck={}", code, request.cardsEach(), deckCode);
		return new CreateRoomResponse(code, token);
	}

	@Transactional
	public JoinRoomResponse join(String roomCode, String displayName, String rateKey) {
		rateLimiter.check("join", rateKey + ":" + roomCode, 20);
		Room room = roomRepository.findByRoomCodeForUpdate(roomCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
		if (room.isClosed()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is closed because a player left");
		}
		if (!List.of("WAITING", "READY").contains(room.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is not accepting players");
		}
		if (roomPlayerRepository.findFirstByRoomIdAndRole(room.getId(), "GUEST").isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room already has a guest");
		}
		String token = tokenHasher.newToken();
		RoomPlayer guest = new RoomPlayer(UUID.randomUUID(), room, displayName.trim(), tokenHasher.hash(token), "GUEST", true);
		roomPlayerRepository.save(guest);
		room.setStatus("READY");
		roomRepository.save(room);
		publishEvent(roomCode, "room_update");
		return new JoinRoomResponse(roomCode, token);
	}

	@Transactional(readOnly = true)
	public RoomLobbyDto lobby(String roomCode, String token) {
		Room room = requireRoom(roomCode);
		RoomPlayer caller = requirePlayer(room, token);
		return lobby(room, caller);
	}

	@Transactional
	public RoomLobbyDto reconnect(String roomCode, String token) {
		Room room = requireRoom(roomCode);
		RoomPlayer caller = requirePlayer(room, token);
		if (room.isClosed()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is closed because a player left");
		}
		boolean wasDisconnected = "DISCONNECTED".equals(caller.getConnectionStatus());
		caller.setConnected();
		roomPlayerRepository.save(caller);
		RoomLobbyDto dto = lobby(room, caller);
		publishEvent(roomCode, wasDisconnected ? "player_reconnected" : "room_update");
		return dto;
	}

	@Transactional
	public RoomLobbyDto heartbeat(String roomCode, String token, String rateKey) {
		rateLimiter.check("heartbeat", rateKey + ":" + roomCode, 60);
		Room room = requireRoom(roomCode);
		RoomPlayer caller = requirePlayer(room, token);
		if (!room.isClosed() && !"LEFT".equals(caller.getConnectionStatus())) {
			boolean wasDisconnected = "DISCONNECTED".equals(caller.getConnectionStatus());
			caller.heartbeat();
			roomPlayerRepository.save(caller);
			if (wasDisconnected) {
				publishEvent(roomCode, "player_reconnected");
			}
		}
		return lobby(room, caller);
	}

	@Transactional
	public RoomLobbyDto leave(String roomCode, String token, String rateKey) {
		rateLimiter.check("leave", rateKey + ":" + roomCode, 20);
		Room room = roomRepository.findByRoomCodeForUpdate(roomCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
		RoomPlayer caller = requirePlayer(room, token);
		caller.setLeft();
		roomPlayerRepository.save(caller);

		if (!room.isClosed()) {
			boolean matchActive = room.getGame() != null && "PLAYING".equals(room.getGame().getStatus());
			if (matchActive) {
				room.getGame().abandon();
				gameRepository.save(room.getGame());
				room.close("ABANDONED", "PLAYER_LEFT", caller.getRole());
			} else {
				room.close("CLOSED", "PLAYER_LEFT", caller.getRole());
			}
			roomRepository.save(room);
			log.info("Room {} closed reason=PLAYER_LEFT by={}", roomCode, caller.getRole());
			publishEvent(roomCode, "player_left");
			publishEvent(roomCode, "room_closed");
		}
		return lobby(room, caller);
	}

	@Transactional
	public RoomLobbyDto start(String roomCode, String token) {
		Room room = roomRepository.findByRoomCodeForUpdate(roomCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
		RoomPlayer host = requireHost(room, token);
		if (room.isClosed()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is closed because a player left");
		}
		if ("PLAYING".equals(room.getStatus()) && room.getGame() != null) {
			return lobby(room, host);
		}
		RoomPlayer guest = requireGuest(room);
		if (!List.of("READY", "WAITING").contains(room.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room cannot be started");
		}
		Game game = createFriendGame(room, host, guest);
		room.setGame(game);
		room.setStatus("PLAYING");
		roomRepository.save(room);
		publishEvent(roomCode, "room_update");
		return lobby(room, host);
	}

	@Transactional
	public RoomLobbyDto rematch(String roomCode, String token) {
		Room room = roomRepository.findByRoomCodeForUpdate(roomCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
		RoomPlayer host = requireHost(room, token);
		if (room.isClosed()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is closed because a player left");
		}
		RoomPlayer guest = requireGuest(room);
		if (!List.of("PLAYING", "COMPLETED").contains(room.getStatus()) && room.getGame() == null) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot rematch before a game");
		}
		Game game = createFriendGame(room, host, guest);
		room.setGame(game);
		room.setStatus("PLAYING");
		roomRepository.save(room);
		publishEvent(roomCode, "room_update");
		return lobby(room, host);
	}

	@Transactional
	public RoundPickResponseDto pick(String roomCode, UUID gameId, int roundNumber, String token,
			String idempotencyKey, String stat, String rateKey) {
		rateLimiter.check("pick", rateKey + ":" + roomCode, 60);
		Room room = requireRoom(roomCode);
		if (room.isClosed()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is closed because a player left");
		}
		if (room.getGame() == null || !room.getGame().getId().equals(gameId) || !"PLAYING".equals(room.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Game does not belong to this room");
		}
		RoomPlayer caller = requirePlayer(room, token);
		caller.heartbeat();
		roomPlayerRepository.save(caller);
		UUID callerGame = gamePlayerRepository.findByGameIdAndPlayerType(gameId, "HOST".equals(caller.getRole()) ? "HUMAN" : "GUEST")
				.orElseThrow().getId();
		RoundPickResponseDto response = roundService.pick(gameId, roundNumber, callerGame, idempotencyKey, stat);
		room.touch();
		roomRepository.save(room);
		Game game = gameRepository.findById(gameId).orElseThrow();
		if ("COMPLETED".equals(game.getStatus())) {
			room.setStatus("COMPLETED");
			roomRepository.save(room);
		}
		publishEvent(roomCode, "room_update");
		return response;
	}

	/** Sweeps inactive players: marks DISCONNECTED after grace threshold, closes room after timeout. */
	@Transactional
	public int sweepInactiveRooms(Instant now) {
		int changed = 0;
		for (Room room : roomRepository.findByStatusIn(List.of("WAITING", "READY", "PLAYING"))) {
			List<RoomPlayer> players = roomPlayerRepository.findByRoomIdOrderByJoinedAtAsc(room.getId());
			boolean shouldClose = false;
			String timedOutRole = null;
			boolean disconnectedAny = false;
			for (RoomPlayer p : players) {
				if (p.getLastSeenAt() == null) continue;
				Duration idle = Duration.between(p.getLastSeenAt(), now);
				if (idle.compareTo(CLOSE_TIMEOUT) >= 0) {
					shouldClose = true;
					timedOutRole = p.getRole();
					break;
				}
				if (idle.compareTo(DISCONNECT_GRACE) >= 0 && "CONNECTED".equals(p.getConnectionStatus())) {
					p.setDisconnected();
					roomPlayerRepository.save(p);
					disconnectedAny = true;
				}
			}
			if (shouldClose) {
				boolean matchActive = room.getGame() != null && "PLAYING".equals(room.getGame().getStatus());
				if (matchActive) {
					room.getGame().abandon();
					gameRepository.save(room.getGame());
					room.close("ABANDONED", "DISCONNECT_TIMEOUT", timedOutRole);
				} else {
					room.close("CLOSED", "DISCONNECT_TIMEOUT", timedOutRole);
				}
				roomRepository.save(room);
				log.info("Room {} closed reason=DISCONNECT_TIMEOUT by={}", room.getRoomCode(), timedOutRole);
				publishEvent(room.getRoomCode(), "room_closed");
				changed++;
			} else if (disconnectedAny) {
				publishEvent(room.getRoomCode(), "player_disconnected");
				changed++;
			}
		}
		return changed;
	}

	private Game createFriendGame(Room room, RoomPlayer host, RoomPlayer guest) {
		Deck deck = deckRepository.findByCodeAndActiveTrue(room.getDeckCode())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deck not found"));
		eligibilityService.validateAvailableCards(deck.getCode(), deck.getId(), room.getCardsEach());
		List<Long> ids = new java.util.ArrayList<>(eligibilityService.eligibleLegendIds(deck.getId()));
		long seed = new SecureRandom().nextLong();
		Collections.shuffle(ids, new Random(seed));
		UUID gid = UUID.randomUUID();
		Game game = new Game(gid, "FRIEND", "MEDIUM", room.getCardsEach(), deck, seed);
		gameRepository.save(game);
		UUID hid = UUID.randomUUID();
		UUID guestId = UUID.randomUUID();
		GamePlayer hp = new GamePlayer(hid, game, host.getDisplayName(), "HUMAN", 1, room.getCardsEach());
		GamePlayer gp = new GamePlayer(guestId, game, guest.getDisplayName(), "GUEST", 2, room.getCardsEach());
		gamePlayerRepository.save(hp);
		gamePlayerRepository.save(gp);
		GamePlayer caller = new Random(seed).nextBoolean() ? hp : gp;
		game.setCurrentTurnPlayer(caller);
		gameRepository.save(game);
		java.util.Map<Long, Legend> legends = legendRepository.findAllById(ids).stream()
				.collect(java.util.stream.Collectors.toMap(Legend::getId, legend -> legend));
		java.util.List<GameCard> cards = new java.util.ArrayList<>();
		for (int i = 0; i < room.getCardsEach(); i++) {
			cards.add(new GameCard(game, hp, legends.get(ids.get(i)), i));
			cards.add(new GameCard(game, gp, legends.get(ids.get(room.getCardsEach() + i)), i));
		}
		gameCardRepository.saveAll(cards);
		return game;
	}

	public void publish(String roomCode) {
		publishEvent(roomCode, "room_update");
	}

	public void publishEvent(String roomCode, String eventName) {
		try {
			Room room = requireRoom(roomCode);
			java.util.Map<String, Object> signal = new java.util.LinkedHashMap<>();
			signal.put("event", eventName);
			signal.put("roomCode", roomCode);
			signal.put("status", room.getStatus());
			signal.put("gameId", room.getGame() == null ? null : room.getGame().getId().toString());
			signal.put("roundCount", room.getGame() == null ? 0 : room.getGame().getRoundCount());
			signal.put("updatedAt", room.getUpdatedAt() == null ? null : room.getUpdatedAt().toString());
			sseRegistry.publishEvent(roomCode, eventName, signal);
		} catch (RuntimeException ignored) {
		}
	}

	private RoomLobbyDto lobby(Room room, RoomPlayer caller) {
		List<RoomPlayerDto> players = roomPlayerRepository.findByRoomIdOrderByJoinedAtAsc(room.getId()).stream()
				.map(p -> {
					boolean isSelf = p.getId().equals(caller.getId());
					return new RoomPlayerDto(p.getId(), p.getDisplayName(), p.getRole(), p.isReady(),
							p.getConnectionStatus(), isSelf, isSelf);
				}).toList();
		UUID gid = room.getGame() == null ? null : room.getGame().getId();
		UUID turn = null;
		boolean turnIsViewer = false;
		int callerCount = 0;
		int opponentCount = 0;
		CardDto callerTop = null;
		com.legendstrumpcards.game.dto.RoundDto last = null;
		int pot = 0;
		if (gid != null) {
			Game game = gameRepository.findById(gid).orElseThrow();
			turn = game.getCurrentTurnPlayer() == null ? null : game.getCurrentTurnPlayer().getId();
			pot = game.getTiePotCardCount();
			UUID callerGame = gamePlayerRepository.findByGameIdAndPlayerType(gid, "HOST".equals(caller.getRole()) ? "HUMAN" : "GUEST")
					.orElseThrow().getId();
			turnIsViewer = turn != null && turn.equals(callerGame);
			callerCount = (int) gameCardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gid, callerGame);
			callerTop = gameCardRepository.findTopCard(gid, callerGame).map(cardMapper::map).orElse(null);
			String opposite = "HOST".equals(caller.getRole()) ? "GUEST" : "HUMAN";
			UUID opp = gamePlayerRepository.findByGameIdAndPlayerType(gid, opposite).orElseThrow().getId();
			opponentCount = (int) gameCardRepository.countByGameIdAndPlayerIdAndInTiePotFalse(gid, opp);
			var r = roundRepository.findLast(gid);
			if (r.isPresent()) {
				last = com.legendstrumpcards.game.application.RoomLobbyRoundMapper.map(
						r.get(), gamePlayerRepository.findByGameIdAndPlayerType(gid, "HUMAN").orElseThrow(), cardMapper);
			}
		}
		return new RoomLobbyDto(room.getRoomCode(), room.getStatus(), gid, room.getCardsEach(),
				room.getDeckCode(), room.getDifficulty(), players, caller.getRole(), turn, turnIsViewer,
				callerCount, opponentCount, pot, callerTop, last, room.getUpdatedAt(),
				room.getClosedReason(), room.getClosedByRole());
	}

	private Room requireRoom(String code) {
		return roomRepository.findByRoomCode(code)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
	}

	private RoomPlayer requirePlayer(Room room, String token) {
		return roomPlayerRepository.findByRoomIdAndGuestTokenHash(room.getId(), tokenHasher.hash(token))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Wrong guest token"));
	}

	private RoomPlayer requireHost(Room room, String token) {
		RoomPlayer p = requirePlayer(room, token);
		if (!"HOST".equals(p.getRole()) || (room.getHostPlayer() == null || !p.getId().equals(room.getHostPlayer().getId()))) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Host token required");
		}
		return p;
	}

	private RoomPlayer requireGuest(Room room) {
		return roomPlayerRepository.findFirstByRoomIdAndRole(room.getId(), "GUEST")
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Guest has not joined"));
	}

	private String generateCode() {
		char[] a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
		SecureRandom r = new SecureRandom();
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < 6; i++) b.append(a[r.nextInt(a.length)]);
		return b.toString();
	}
}
