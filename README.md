# Legends Trump Cards

A server-authoritative ODI cricket trump-card battle game built with React 19 + Vite + TypeScript and Spring Boot 4 + Java 21 + PostgreSQL + Flyway.

**Live Demo:** https://legends-trump-cards.up.railway.app

> **Disclaimer:** Legends Trump Cards is an unofficial, fan-made cricket trump-card project. It is not affiliated with, endorsed by, or connected to the ICC, BCCI, any national cricket board, or any player. The app uses original vector crests and dark fantasy battlefield artwork only — no player photos, official logos, or copyrighted jerseys.

## Features
- **Play vs Computer:** Easy, Medium (deck percentile), and Hard (deck percentile + seen-card tracking) AI on a 5, 10, 15, 25, or 50-card match.
- **Play with Friend:** Real-time 2-player rooms via 6-character code & invite link, header-authenticated SSE + polling sync, presence heartbeat, leave confirmation, and automatic room closure.
- **Collection:** Browse, search, and filter the unified 120-player `2026_ODI_V1` Legends catalog with calibrated `v1.1` overall ratings and rarity tiers (`LEGEND`, `EPIC`, `RARE`, `CLASSIC`).
- **Server-Authoritative Engine:** Hidden opponent card stays server-side until round resolution; pessimistic locking and `Idempotency-Key` prevent duplicate picks or stale state.

## Architecture

Each backend feature module separates `api/` (controllers), `application/` (services), `infrastructure/` (JPA repositories & mappers), `domain/` (entities & rules), and `dto/`:

- `frontend/`: React 19 + Vite + TypeScript (`home`, `game`, `room`, `collection`, `shared`, `styles/war-theme.css`)
- `backend/src/main/java/com/legendstrumpcards/game`: solo match lifecycle, round resolution, AI, deck eligibility
- `backend/src/main/java/com/legendstrumpcards/room`: friend rooms, SSE event stream, presence heartbeat/cleanup
- `backend/src/main/java/com/legendstrumpcards/legend`: ODI legend catalog & filtering
- `backend/src/main/java/com/legendstrumpcards/seed`: idempotent CSV importer (`2026_ODI_V1`) & `v1.1` rating formula
- `backend/src/main/java/com/legendstrumpcards/health`: health endpoint
- `backend/src/main/java/com/legendstrumpcards/common`: CORS allowlist & global error handling
- `backend/src/main/resources/db/migration`: Flyway PostgreSQL migrations (`V1`–`V10`)

See [docs/architecture.md](docs/architecture.md) and [docs/game-rules.md](docs/game-rules.md) for details.

## Local Setup

```powershell
# 1. Start PostgreSQL (Docker)
docker compose up -d postgres

# 2. Run backend (dev profile, optionally enable seed once)
cd backend
$env:SEED_ENABLED="true"
.\gradlew.bat bootRun --args="--spring.profiles.active=dev"

# 3. Run frontend
cd ../frontend
Copy-Item .env.example .env
npm ci
npm run dev
```

- Frontend: `http://localhost:5173`
- Backend health: `http://localhost:8080/api/health`

PostgreSQL defaults to `localhost:5432`, database `legends_trump_cards`, user `legends`, password `legends` for local Docker only. Production deployments must supply credentials via environment variables (see [docs/deployment.md](docs/deployment.md)).

## Verification

```powershell
# Backend tests
cd backend && .\gradlew.bat test

# Frontend lint, tests & production build
cd frontend && npm run lint && npm test && npm run build
```

## Contributing & License
- See [CONTRIBUTING.md](CONTRIBUTING.md) for branching, PR, CODEOWNERS review, and CI requirements.
- Licensed under the [MIT License](LICENSE).
