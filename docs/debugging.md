# Debugging Guide

## 1. `Failed to fetch` / CORS Error in Browser
- Ensure the backend is running on `http://localhost:8080`.
- Check `frontend/.env` has `VITE_API_BASE_URL=http://localhost:8080`.
- Confirm `app.cors.allowed-origins` allows `http://localhost:5173` and `http://127.0.0.1:5173`.
- Restart the backend after changing properties or Java config.

## 2. `NoClassDefFoundError` in IntelliJ
- Happens when Gradle or a branch switch rebuilds `backend/build/classes` while an older IntelliJ JVM is running.
- Fix: stop the server, run **Build → Rebuild Project** (or `.\gradlew.bat clean bootRun --args="--spring.profiles.active=dev"`), then start again.

## 3. `409 Conflict` — Deck Eligibility (`Deck has X eligible legends; Y are required`)
- In `default`/prod profile, only **verified** legends are eligible (`app.catalog.include-unverified=false`).
- Run locally with `--spring.profiles.active=dev` and ensure `2026_ODI_V1` was imported via `SEED_ENABLED=true`.
- For **50 cards each**, you must use `ALL_2026_ODI` (100 cards required).

## 4. `409 Conflict` — `It is the opponent's turn to call`
- The backend enforces turn ownership strictly. On a solo game, when `game.callerIsViewer === false`, use `POST /api/games/{gameId}/rounds/{roundNumber}/computer-turn` (the **Let Computer Call →** button in the UI).

## 5. Stale Round / Mismatched Card After Reveal
- Open DevTools → **Network** and inspect the `POST .../pick` response:
  - `round.humanCard`, `round.opponentCard`, `round.pickedStat`, `round.humanValue`, `round.opponentValue`, `round.callerIsHuman`, `round.winnerIsHuman` describe the resolved round.
  - `game.humanTopCard` is the **next** round's card (must NOT appear while `phase === 'revealed'`).
- In `frontend/src/features/game/matchState.ts`, `selectMatchView` enforces this separation. Run `npm --prefix frontend test` to verify invariants.

## 6. Useful Database Checks
```sql
SELECT COUNT(*), verified, active FROM legends GROUP BY verified, active;
SELECT d.code, COUNT(dc.legend_id) FROM decks d LEFT JOIN deck_cards dc ON d.id = dc.deck_id GROUP BY d.code;
SELECT id, status, round_count, tie_pot_card_count, current_turn_player_id FROM games ORDER BY created_at DESC LIMIT 5;
SELECT file_name, status, rows_seen, finished_at FROM import_audit ORDER BY id DESC LIMIT 10;
```

## 7. Quick Health Check
- Backend: `GET http://localhost:8080/api/health` and `GET http://localhost:8080/actuator/health`
- OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- PostgreSQL: `docker compose ps` (if another local project like SquadBoard occupies `5432`, run with `POSTGRES_PORT=5433` and set `DATABASE_URL=jdbc:postgresql://localhost:5433/legends_trump_cards`)
