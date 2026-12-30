# Contributing Guide

## Branching & Commits
- Branch from `main` using `feat/*`, `fix/*`, or `refactor/*`.
- Use **Conventional Commits** (`feat: ...`, `fix: ...`, `docs: ...`, `test: ...`, `refactor: ...`).
- Never push directly to `main`; open a PR and wait for CI checks to pass before merging.

## Verification Commands
Run all of these before opening or merging a PR:

### Backend
```powershell
Set-Location backend
.\gradlew.bat test
```

### Frontend
```powershell
Set-Location frontend
npm run lint
npm test
npm run build
```

## Code Conventions
- **Backend (Java 21 / Spring Boot 4):**
  - Feature-based packages (`game`, `room`, `legend`, `seed`, `common`).
  - Keep JPA entities separate from API DTOs.
  - Use Flyway migrations (`V8__...sql`) for new schema changes; never edit applied migrations.
  - Do not use `JdbcTemplate` in `game/` or `room/` runtime services.
  - Keep tabs for indentation in Java (matches existing repository convention).
- **Frontend (React 19 / TypeScript / Vite):**
  - Feature-based folders (`home`, `game`, `room`, `collection`, `shared`).
  - Put stat labels, formatting, and direction in `src/features/shared/format/stats.ts`.
  - Keep API calls in typed modules and handle loading/error/empty states.
  - 2-space indentation, single quotes, no semicolons (checked by `oxlint` and `tsc -b`).
  - Respect `prefers-reduced-motion` for all animations.

## CI Pipeline
Defined in `.github/workflows/ci.yml`:
- **Backend tests:** `./gradlew test` (uses Testcontainers PostgreSQL).
- **Frontend checks:** `npm ci`, `npm run lint`, `npm test`, `npm run build`.
