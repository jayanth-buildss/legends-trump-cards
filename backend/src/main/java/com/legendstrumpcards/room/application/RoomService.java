package com.legendstrumpcards.room.application;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.legendstrumpcards.game.domain.GameRules;
import com.legendstrumpcards.game.dto.CardDto;
import com.legendstrumpcards.game.dto.RoundDto;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import com.legendstrumpcards.game.infrastructure.GameCardRepository;
import com.legendstrumpcards.game.infrastructure.GameRepository;
import com.legendstrumpcards.game.infrastructure.GameRow;
import com.legendstrumpcards.game.infrastructure.GameRoundRepository;
import com.legendstrumpcards.room.domain.RoomPlayerRow;
import com.legendstrumpcards.room.domain.RoomRow;
import com.legendstrumpcards.room.dto.CreateRoomRequest;
import com.legendstrumpcards.room.dto.CreateRoomResponse;
import com.legendstrumpcards.room.dto.JoinRoomResponse;
import com.legendstrumpcards.room.dto.RoomLobbyDto;
import com.legendstrumpcards.room.dto.RoomPlayerDto;
import com.legendstrumpcards.room.infrastructure.FixedWindowRateLimiter;
import com.legendstrumpcards.room.infrastructure.GuestTokenHasher;
import com.legendstrumpcards.room.infrastructure.RoomRepository;
import com.legendstrumpcards.room.infrastructure.RoomSseRegistry;

@Service
public class RoomService {
	private final RoomRepository roomRepository;
	private final GameRepository gameRepository;
	private final GameCardRepository cardRepository;
	private final GameRoundRepository roundRepository;
	private final GuestTokenHasher tokenHasher;
	private final FixedWindowRateLimiter rateLimiter;
	private final RoomSseRegistry sseRegistry;
	private final RoomRoundService roundService;

	public RoomService(
			RoomRepository roomRepository,
			GameRepository gameRepository,
			GameCardRepository cardRepository,
			GameRoundRepository roundRepository,
			GuestTokenHasher tokenHasher,
			FixedWindowRateLimiter rateLimiter,
			RoomSseRegistry sseRegistry,
			RoomRoundService roundService) {
		this.roomRepository = roomRepository;
		this.gameRepository = gameRepository;
		this.cardRepository = cardRepository;
		this.roundRepository = roundRepository;
		this.tokenHasher = tokenHasher;
		this.rateLimiter = rateLimiter;
		this.sseRegistry = sseRegistry;
		this.roundService = roundService;
	}

	@Transactional
	public CreateRoomResponse create(CreateRoomRequest request, String rateKey) {
		rateLimiter.check("create", rateKey, 10);
		GameRules.validateCardsEach(request.cardsEach());
		Long deckId = gameRepository.findActiveDeckId(request.deckCode());
		if (deckId == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,
				"Deck not found: " + request.deckCode());

		String code;
		do {
			code = generateCode();
		} while (roomRepository.roomCodeExists(code));

		UUID roomId = UUID.randomUUID();
		UUID hostId = UUID.randomUUID();
		String token = tokenHasher.newToken();
		RoomRow room = new RoomRow(roomId, code, hostId, request.cardsEach(), request.deckCode(),
				"WAITING", null, "MEDIUM", Instant.now(), Instant.now(),
				Instant.now().plusSeconds(24 * 60 * 60));
		roomRepository.insertRoom(room, deckId);
		roomRepository.insertPlayer(hostId, roomId, request.hostDisplayName().trim(),
				"HOST", tokenHasher.hash(token));
		return new CreateRoomResponse(code, token);
	}

	@Transactional
	public JoinRoomResponse join(String roomCode, String displayName, String rateKey) {
		rateLimiter.check("join", rateKey + ":" + roomCode, 20);
		RoomRow room = roomRepository.findByCodeForUpdate(roomCode);
		if (!List.of("WAITING", "READY").contains(room.status())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is not accepting players");
		}
		RoomPlayerRow guest = roomRepository.findGuest(room.id());
		if (guest != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Room already has a guest");

		UUID guestId = UUID.randomUUID();
		String token = tokenHasher.newToken();
		roomRepository.insertPlayer(guestId, room.id(), displayName.trim(),
				"GUEST", tokenHasher.hash(token));
		roomRepository.setReady(room.id());
		publish(roomCode);
		return new JoinRoomResponse(roomCode, token);
	}

	@Transactional(readOnly = true)
	public RoomLobbyDto lobby(String roomCode, String token) {
		RoomRow room = roomRepository.findByCode(roomCode);
		RoomPlayerRow caller = roomRepository.findPlayerByToken(roomCode, tokenHasher.hash(token));
		return lobby(room, caller);
	}

	@Transactional
	public RoomLobbyDto reconnect(String roomCode, String token) {
		RoomRow room = roomRepository.findByCode(roomCode);
		RoomPlayerRow caller = roomRepository.findPlayerByToken(roomCode, tokenHasher.hash(token));
		roomRepository.setPlayerConnected(caller.id());
		RoomLobbyDto lobby = lobby(room, caller);
		publish(roomCode);
		return lobby;
	}

	@Transactional
	public RoomLobbyDto start(String roomCode, String token) {
		RoomRow room = roomRepository.findByCodeForUpdate(roomCode);
		RoomPlayerRow host = requireHost(room, token);
		RoomPlayerRow guest = roomRepository.findGuest(room.id());
		if (guest == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Guest has not joined");
		if (!"READY".equals(room.status()) && !"WAITING".equals(room.status())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room cannot be started");
		}
		UUID gameId = createFriendGame(room, host, guest);
		roomRepository.setStatusAndGame(room.id(), "PLAYING", gameId);
		RoomLobbyDto lobby = lobby(roomRepository.findByCode(roomCode),
				roomRepository.findPlayerByToken(roomCode, tokenHasher.hash(token)));
		publish(roomCode);
		return lobby;
	}

	@Transactional
	public RoomLobbyDto rematch(String roomCode, String token) {
		RoomRow room = roomRepository.findByCodeForUpdate(roomCode);
		RoomPlayerRow host = requireHost(room, token);
		RoomPlayerRow guest = roomRepository.findGuest(room.id());
		if (guest == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Guest has not joined");
		if (!List.of("PLAYING", "COMPLETED").contains(room.status())
				&& room.gameId() == null) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot rematch before a game");
		}
		UUID gameId = createFriendGame(room, host, guest);
		roomRepository.setStatusAndGame(room.id(), "PLAYING", gameId);
		RoomLobbyDto lobby = lobby(roomRepository.findByCode(roomCode),
				roomRepository.findPlayerByToken(roomCode, tokenHasher.hash(token)));
		publish(roomCode);
		return lobby;
	}

	@Transactional
	public RoundPickResponseDto pick(String roomCode, UUID gameId, int roundNumber,
			String token, String idempotencyKey, String stat, String rateKey) {
		rateLimiter.check("pick", rateKey + ":" + roomCode, 60);
		RoomRow room = roomRepository.findByCode(roomCode);
		if (!roomCode.equals(room.roomCode()) || room.gameId() == null
				|| !room.gameId().equals(gameId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Game does not belong to this room");
		}
		if (!"PLAYING".equals(room.status())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is not playing");
		}
		RoomPlayerRow caller = roomRepository.findPlayerByToken(roomCode, tokenHasher.hash(token));
		UUID callerGamePlayerId = gameRepository.findPlayerId(gameId,
				"HOST".equals(caller.role()) ? "HUMAN" : "GUEST");
		RoundPickResponseDto response = roundService.pick(gameId, roundNumber,
				callerGamePlayerId, idempotencyKey, stat);
		roomRepository.touch(room.id());
		GameRow game = gameRepository.findById(gameId);
		if ("COMPLETED".equals(game.status())) roomRepository.setStatus(room.id(), "COMPLETED");
		publish(roomCode);
		return response;
	}

	public void publish(String roomCode) {
		try {
			RoomRow room = roomRepository.findByCode(roomCode);
			for (RoomPlayerRow player : roomRepository.findPlayers(room.id())) {
				sseRegistry.publish(roomCode, lobby(room, player));
			}
		} catch (RuntimeException ignored) {
			// SSE is best-effort and must not fail state-changing requests.
		}
	}

	private RoomPlayerRow requireHost(RoomRow room, String token) {
		RoomPlayerRow host = roomRepository.findPlayerByToken(room.roomCode(), tokenHasher.hash(token));
		if (!"HOST".equals(host.role()) || !host.id().equals(room.hostPlayerId())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Host token required");
		}
		return host;
	}

	private UUID createFriendGame(RoomRow room, RoomPlayerRow host, RoomPlayerRow guest) {
		Long deckId = gameRepository.findActiveDeckId(room.deckCode());
		if (deckId == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,
				"Deck not found: " + room.deckCode());
		List<Long> legendIds = gameRepository.findEligibleLegendIds(deckId);
		int required = room.cardsEach() * 2;
		if (legendIds.size() < required) throw new ResponseStatusException(HttpStatus.CONFLICT,
				"Deck has " + legendIds.size() + " eligible legends; " + required + " are required");

		long seed = new SecureRandom().nextLong();
		Collections.shuffle(legendIds, new Random(seed));
		UUID gameId = UUID.randomUUID();
		gameRepository.insertFriendGame(gameId, "MEDIUM", room.cardsEach(), deckId, seed);
		UUID hostGameId = UUID.randomUUID();
		UUID guestGameId = UUID.randomUUID();
		gameRepository.insertPlayer(hostGameId, gameId, host.displayName(), "HUMAN", 1, room.cardsEach());
		gameRepository.insertPlayer(guestGameId, gameId, guest.displayName(), "GUEST", 2, room.cardsEach());
		UUID caller = new Random(seed).nextBoolean() ? hostGameId : guestGameId;
		gameRepository.setCurrentTurn(gameId, caller);
		for (int i = 0; i < room.cardsEach(); i++) {
			cardRepository.insert(gameId, hostGameId, legendIds.get(i), i);
			cardRepository.insert(gameId, guestGameId, legendIds.get(room.cardsEach() + i), i);
		}
		return gameId;
	}

	private RoomLobbyDto lobby(RoomRow room, RoomPlayerRow caller) {
		List<RoomPlayerDto> players = roomRepository.findPlayers(room.id()).stream()
				.map(player -> new RoomPlayerDto(player.id(), player.displayName(), player.role(),
						player.ready(), player.connectionStatus(), player.id().equals(caller.id())))
				.toList();

		UUID gameId = room.gameId();
		UUID currentTurn = null;
		int callerCount = 0;
		int opponentCount = 0;
		CardDto callerTop = null;
		RoundDto lastRound = null;
		if (gameId != null) {
			GameRow game = gameRepository.findById(gameId);
			currentTurn = game.callerPlayerId();
			UUID callerGameId = gameRepository.findPlayerId(gameId,
					"HOST".equals(caller.role()) ? "HUMAN" : "GUEST");
			callerCount = cardRepository.countActive(gameId, callerGameId);
			RoomPlayerRow opponent = "HOST".equals(caller.role())
					? roomRepository.findGuest(room.id()) : roomRepository.findHost(room.id());
			if (opponent != null) {
				UUID opponentGameId = gameRepository.findPlayerId(gameId,
						"HOST".equals(opponent.role()) ? "HUMAN" : "GUEST");
				opponentCount = cardRepository.countActive(gameId, opponentGameId);
			}
			callerTop = cardRepository.findTopCard(gameId, callerGameId);
			lastRound = roundRepository.findLast(gameId);
		}
		return new RoomLobbyDto(room.roomCode(), room.status(), gameId, room.cardsEach(),
				room.deckCode(), room.difficulty(), players, currentTurn, callerCount,
				opponentCount,
				gameId == null ? 0 : gameRepository.findById(gameId).tiePotCardCount(),
				callerTop, lastRound, room.updatedAt());
	}

	private String generateCode() {
		String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
		SecureRandom random = new SecureRandom();
		StringBuilder code = new StringBuilder();
		for (int i = 0; i < 6; i++) code.append(alphabet.charAt(random.nextInt(alphabet.length())));
		return code.toString();
	}
}
