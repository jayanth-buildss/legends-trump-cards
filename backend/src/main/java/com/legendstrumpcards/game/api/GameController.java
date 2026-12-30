package com.legendstrumpcards.game.api;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.legendstrumpcards.game.application.GameService;
import com.legendstrumpcards.game.dto.CreateGameRequest;
import com.legendstrumpcards.game.dto.GameStateDto;
import com.legendstrumpcards.game.dto.RoundPickRequest;
import com.legendstrumpcards.game.dto.RoundPickResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/games")
@Tag(name = "Games")
public class GameController {

	private final GameService gameService;

	public GameController(GameService gameService) {
		this.gameService = gameService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Create a server-authoritative match against the computer")
	public GameStateDto create(@Valid @RequestBody CreateGameRequest request) {
		return gameService.createComputerGame(request);
	}

	@GetMapping("/{gameId}")
	@Operation(summary = "Get the caller-safe state of a game")
	public GameStateDto get(@PathVariable UUID gameId) {
		return gameService.getGame(gameId);
	}

	@PostMapping("/{gameId}/rounds/{roundNumber}/pick")
	@Operation(summary = "Pick a stat and resolve one round")
	public RoundPickResponseDto pick(
			@PathVariable UUID gameId,
			@PathVariable int roundNumber,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
			@Valid @RequestBody RoundPickRequest request) {
		return gameService.pick(gameId, roundNumber, idempotencyKey, request.stat());
	}

	@PostMapping("/{gameId}/rounds/{roundNumber}/computer-turn")
	@Operation(summary = "Resolve one round when it is the computer's turn to call")
	public RoundPickResponseDto computerTurn(
			@PathVariable UUID gameId,
			@PathVariable int roundNumber,
			@RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
		return gameService.computerTurn(gameId, roundNumber, idempotencyKey);
	}
}
