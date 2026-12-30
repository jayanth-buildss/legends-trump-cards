# Legends Trump Cards

A server-authoritative cricket trump-card game built with a React/Vite frontend and a Spring Boot/JPA backend.

**Play:** https://legends-trump-cards.up.railway.app

## Architecture

- `frontend/`: mobile-first React and TypeScript application.
- `backend/`: Spring Boot Java 21 API.
- `backend/src/main/java/com/legendstrumpcards/legend`: legend catalog entities, repositories, specifications, DTOs, and APIs.
- `backend/src/main/java/com/legendstrumpcards/game`: game rules, server-authoritative round resolution, computer opponent selection, and APIs.
- `backend/src/main/java/com/legendstrumpcards/common`: shared validation and error responses.
- `backend/src/main/resources/db/migration`: PostgreSQL/Flyway schema migrations.

Game and room state is persisted in PostgreSQL. Clients do not decide round winners or receive an opponent's hidden top card before reveal.

## Persistence

JPA entities and Spring Data JPA repositories are the default for game, room, deck, and card persistence. PostgreSQL/JPA
optimistic locking (`@Version`) protects game state; round operations also use a pessimistic game lock for idempotent,
single-round updates. JdbcTemplate is not used by the game or room application slice; it is used only in test setup and
should remain out of feature runtime code unless a future explicitly reviewed bulk/import or analytics operation requires it.

## 2026 ODI Edition seed data

The V1 dataset edition is `2026_ODI_V1`. The paused V1 catalog contains 120 attached CSV rows:

- `backend/src/main/resources/data/seed/legend-core-60.csv`
- `backend/src/main/resources/data/seed/era-stars-60.csv`

The importer is disabled by default. Enable it only explicitly:

```powershell
Set-Location backend
set SEED_ENABLED=true
.\gradlew bootRun
```

The importer uses Apache Commons CSV, PostgreSQL advisory locking, SHA-256 file deduplication, and a JPA-first upsert/diff path. It does not delete missing players.

Catalog verification filtering remains public-safe. Set `app.catalog.include-unverified=true` only in development:

- default/prod: verified legends only;
- dev profile: complete pending-audit cards may be included by local tooling only, with incomplete-audit warning.

### Rating formula `v1.0`

Volume gating is applied to batting and bowling ratings:

- batting: 25+ matches and 1,000+ runs;
- bowling: 25+ matches and 50+ wickets;
- fielding: 25+ matches, otherwise rating starts at zero;
- experience: `matches / 350`, capped at 100.

Component weights:

- batting: runs 40%, batting average 25%, strike rate 20%, hundreds 15%;
- bowling: wickets 55%, lower bowling average 25%, lower economy 20%;
- fielding: matches 30%, catches 70%;
- overall: batting 35%, bowling 25%, fielding 20%, experience 20%.

Rarity thresholds: LEGEND >=85, EPIC >=78, RARE >=70, CLASSIC <=69.

The legend module is intentionally kept in a small flat vertical slice for now. It can move to `api/application/domain/infrastructure/dto` when it grows enough to justify the extra package boundaries.

## Local setup

```powershell
docker compose up -d postgres

cd backend
.\gradlew test
.\gradlew bootRun

cd ../frontend
npm ci
npm run dev
```

Copy `frontend/.env.example` to `frontend/.env` and set `VITE_API_BASE_URL` for the backend API.

## Local playtest eligibility

Production defaults to verified-only legends. Set `SPRING_PROFILES_ACTIVE=dev` locally to include
active complete/near-complete pending-audit cards in catalog and game/room deck eligibility:

- `LEGEND_CORE`: 60 cards
- `ERA_STARS`: 60 cards
- `ALL_2026_ODI`: 120 cards
- 50 cards each requires `ALL_2026_ODI`

The default `app.catalog.include-unverified=false` is never changed by production configuration.

PostgreSQL defaults to `localhost:5432`, database `legends_trump_cards`, user `legends`, and password `legends` for local Docker only. Production values must come from environment variables.

## Data and player management

Player additions and removals are data-driven. Do not add hardcoded player lists to Java or React.

Importers must:
- validate duplicates and required ODI fields;
- require a source URL and `stats_as_of` date;
- preserve verification status;
- skip unverified rows;
- be idempotent;
- support dry-run mode.

## 2026 ODI seed importer

Place the two seed CSVs in `backend/src/main/resources/data/seed/`. The importer reads
`legend-core-60.csv` and `era-stars-60.csv`, validates 120 unique rows, and imports
`Edition 2026_ODI_V1`.

External IDs are deterministic slugs derived from `name-country`, for example
`sachin-tendulkar-india`. The CSV `external_id` must match this value.

The formula version is `1.0`. Ratings are stored in `legend_ratings` and raw ODI fields
remain in `legend_stats`. Overall rarity thresholds are: LEGEND 85+, EPIC 78+, RARE 70+,
otherwise CLASSIC. Bowling-average and economy are lower-is-better; batting volume,
strike rate, runs, wickets, catches, matches, and highest score use performance
volume gates rather than guessed values.

Run with `app.seed.enabled=true` (and a profile/dev database) for automatic startup import.
The default is false. Use the public `SeedImportService.dryRun()` method for a diff-only
validation. PostgreSQL advisory lock `61012026` serializes real imports. Successful file
SHA-256 hashes are audited and skipped on later runs.

Catalog profile behavior:

- Development: set `app.catalog.include-unverified=true` to inspect incomplete records.
- Production: keep `app.catalog.include-unverified=false` (the default).

To add a player, add a verified seed/import row with its legend record, ODI stats, deck membership, and active status. Do not guess career stats.

To remove a referenced player, set `legends.active = false`. Never hard delete a legend referenced by decks or game history.

## API documentation

When the backend is running, OpenAPI JSON is available from `/v3/api-docs` and the Swagger UI from `/swagger-ui/index.html`.

## Room live updates

The room API supports Server-Sent Events at `GET /api/rooms/{roomCode}/events` with `X-Guest-Token`. The web UI uses short polling for lobby/match state so custom-token authentication remains reliable across browsers and avoids a WebSocket handshake dependency. State-changing room operations publish SSE updates for connected clients.

## Contributing

- Keep feature code in feature-based packages.
- Keep JPA entities separate from API DTOs.
- Centralize game rules and stat metadata.
- Use Flyway migrations for schema changes.
- Add focused unit or integration tests for every behavior change.
- Run backend tests and frontend build before opening or merging a PR.

## Documentation

- [docs/architecture.md](docs/architecture.md) — system diagram, modules, solo/room flows, and data model
- [docs/game-rules.md](docs/game-rules.md) — ODI stats, direction, tie pot, AI tiers, and Rating Formula `v1.0`
- [docs/data-sync.md](docs/data-sync.md) — CSV seed importer, `external_id`, editions, and verification gate
- [docs/debugging.md](docs/debugging.md) — common errors (`409`, CORS, stale classpath, stale reveal), DB checks
- [docs/contributing.md](docs/contributing.md) — branching, commits, formatting, tests, and CI
- [docs/deployment.md](docs/deployment.md) — Railway + Neon deployment runbook, env vars, smoke tests, and recovery
