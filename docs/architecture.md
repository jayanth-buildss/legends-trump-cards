# Architecture

Legends Trump Cards is a **server-authoritative** ODI cricket trump-card game. The backend owns all card shuffling, turn order, stat comparisons, tie pots, and win detection. The frontend renders only what the API exposes—never receiving the opponent's hidden top card before reveal.

## System Overview

```text
+-----------------------------------+        REST / JSON (+ optional SSE)        +-------------------------------------+
|        React 19 + Vite SPA        |  --------------------------------------->  |       Spring Boot 4 (Java 21)       |
|  http://localhost:5173            |  <---------------------------------------  |  http://localhost:8080              |
+-----------------------------------+                                            +-------------------------------------+
  features/                                                                        com.legendstrumpcards/
  - home/         Landing & rules                                                  - legend/    Catalog & specs
  - game/         Setup, Match Centre,                                             - game/      Engine, AI, decks
                  TrumpCard, state machine                                         - room/      Online lobbies & SSE
  - room/         Create, Join, Lobby                                              - seed/      CSV importer & ratings
  - collection/   Filterable catalog & modal                                       - common/    CORS & error handler
  - shared/       TopBar, API client,                                                            |
                  stat registry, formatters                                                      v
                                                                                 +-------------------------------------+
                                                                                 |     PostgreSQL 17 + Flyway (V1-V7)  |
                                                                                 |  JPA-first persistence (@Version)   |
                                                                                 +-------------------------------------+
```

## Persistence Rules
- **JPA-first:** Game, room, deck, legend, and card runtime code uses Spring Data JPA repositories.
- **No `JdbcTemplate` in game/room runtime code:** `JdbcTemplate` is reserved for test fixtures and the advisory-locked seed importer.
- **Locking:** `games.version` provides optimistic locking; round resolution also takes a pessimistic lock (`findByIdForUpdate`) so double taps and concurrent retries are safe and idempotent.

## Solo Match Flow
1. `POST /api/games` creates a game, shuffles eligible deck cards with a server seed, deals `cardsEach` to `HUMAN` and `COMPUTER`, and picks the first caller.
2. Client renders `game.humanTopCard` (left) and a hidden card back (right).
3. If `game.callerIsViewer === true`: human picks a stat via `POST /api/games/{gameId}/rounds/{roundNumber}/pick` with `Idempotency-Key`. Sending a human pick on the computer's turn returns `409 Conflict`.
4. If `game.callerIsViewer === false`: client calls `POST /api/games/{gameId}/rounds/{roundNumber}/computer-turn` (server picks stat using AI tier).
5. Client enters **revealed** phase where **both cards, values, and winner banner come exclusively from `result.round`** so the next round's card never bleeds into the reveal.
6. User clicks **Next Round** (or presses Enter/Space) to clear `revealedRound` and display the updated `game.humanTopCard`.

## Friend Room Flow
1. Host calls `POST /api/rooms` → receives `roomCode` + `hostGuestToken` (stored in `sessionStorage`).
2. Guest calls `POST /api/rooms/{roomCode}/join` → receives `guestGuestToken`.
3. Lobby (`GET /api/rooms/{roomCode}`) polls every 3s (SSE stream also exists at `/api/rooms/{roomCode}/events`).
4. Host calls `POST /api/rooms/{roomCode}/start` to create a `FRIEND` game and deal cards.
5. Turns use `POST /api/rooms/{roomCode}/games/{gameId}/rounds/{roundNumber}/pick` with `X-Guest-Token` and `Idempotency-Key`. `RoomLobbyDto.currentTurnIsViewer` tells each player authoritatively whose turn it is.
6. `POST /api/rooms/{roomCode}/rematch` starts a fresh game in the same room.

## Data Model (Flyway V1–V7)
- `legends` (`external_id` unique, `era`, `rarity`, `active`, `verified`, `source_url`, `stats_as_of`)
- `legend_stats` (raw ODI stats, `formula_version`, nullable `catches`/`bowling_average`/`economy`)
- `legend_ratings` (edition-scoped ratings from `StatRegistry`)
- `decks`, `deck_cards`, `deck_seed_metadata`
- `editions`, `import_audit`
- `games`, `game_players`, `game_cards` (`in_tie_pot`), `game_rounds` (`idempotency_key`)
- `rooms`, `room_players` (`guest_token_hash`, `connection_status`)
