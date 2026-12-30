# Legends Trump Cards

A server-authoritative cricket trump-card game built with a React/Vite frontend and a Spring Boot/JPA/JdbcTemplate backend.

## Architecture

- `frontend/`: mobile-first React and TypeScript application.
- `backend/`: Spring Boot Java 21 API.
- `backend/src/main/java/com/legendstrumpcards/legend`: legend catalog entities, repositories, specifications, DTOs, and APIs.
- `backend/src/main/java/com/legendstrumpcards/game`: game rules, server-authoritative round resolution, computer opponent selection, and APIs.
- `backend/src/main/java/com/legendstrumpcards/common`: shared validation and error responses.
- `backend/src/main/resources/db/migration`: PostgreSQL/Flyway schema migrations.

Game and room state is persisted in PostgreSQL. Clients do not decide round winners or receive an opponent's hidden top card before reveal.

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

To add a player, add a verified seed/import row with its legend record, ODI stats, deck membership, and active status. Do not guess career stats.

To remove a referenced player, set `legends.active = false`. Never hard delete a legend referenced by decks or game history.

## API documentation

When the backend is running, OpenAPI JSON is available from `/v3/api-docs` and the Swagger UI from `/swagger-ui/index.html`.

## Contributing

- Keep feature code in feature-based packages.
- Keep JPA entities separate from API DTOs.
- Centralize game rules and stat metadata.
- Use Flyway migrations for schema changes.
- Add focused unit or integration tests for every behavior change.
- Run backend tests and frontend build before opening or merging a PR.

A server-authoritative cricket trump-card game built with React, Vite, TypeScript, Spring Boot, Java 21, PostgreSQL, and Flyway.

## Local development

```powershell
docker compose up -d postgres

cd backend
.\gradlew bootRun

cd ../frontend
npm run dev
```

## Verification

```powershell
cd backend
.\gradlew test

cd ../frontend
npm run build
```
