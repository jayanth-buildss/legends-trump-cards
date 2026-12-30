# Deployment Runbook — Railway + Neon PostgreSQL

Deploy **Legends Trump Cards** as a completely **separate** project and database from SquadBoard (do not share Neon databases, Railway services, or environment variables).

## Production
| | |
|---|---|
| User-facing URL | https://legends-trump-cards.up.railway.app |
| Backend API (not user-facing) | https://legends-backend-production.up.railway.app |
| Backend health | https://legends-backend-production.up.railway.app/actuator/health |
| `CORS_ALLOWED_ORIGINS` | `https://legends-trump-cards.up.railway.app` (no trailing slash) |
| Railway project / services | `legends-trump-cards` / `legends-frontend`, `legends-backend` |
| Railway region | Southeast Asia, Singapore (`asia-southeast1-eqsg3a`), both services |

The public domain is set on the frontend service under **Settings → Networking → Public Networking**. If it changes, update `CORS_ALLOWED_ORIGINS` on the backend and redeploy it. The old `legends-frontend-production.up.railway.app` address no longer resolves to the app.

---

## Architecture
- **Database:** Neon PostgreSQL 17 (dedicated project: `legends-trump-cards`)
- **Backend:** Railway service (`Root Directory: backend`, builds `backend/Dockerfile`, listens on `$PORT`, `SPRING_PROFILES_ACTIVE=prod`)
- **Frontend:** Railway service (`Root Directory: frontend`, builds `frontend/Dockerfile`, serves static Vite build via Nginx with SPA fallback on `$PORT`)

---

## Exact Environment Variables

### Backend (Railway → Backend Service → Variables)
| Variable | Value / Example | Required |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` | Yes |
| `DATABASE_URL` | `jdbc:postgresql://<neon-host>/<db>?sslmode=require` | Yes |
| `DATABASE_USERNAME` | `<neon-role>` | Yes |
| `DATABASE_PASSWORD` | `<neon-password>` | Yes |
| `CORS_ALLOWED_ORIGINS` | `https://<frontend-domain>` (comma-separated, no trailing slash) | Yes |
| `SEED_ENABLED` | `true` for first deploy only, then set back to `false` | Optional |
| `INCLUDE_UNVERIFIED` | `false` in prod (`true` only in staging for playtests) | Optional |
| `SPRINGDOC_ENABLED` | `false` in prod (`true` only in staging) | Optional |
| `DB_POOL_MAX` | `8` (stay well under Neon free-tier connection limits) | Optional |
| `PORT` | Provided automatically by Railway | Auto |

> **Important:** Convert Neon's `postgresql://user:pass@host/db?sslmode=require` into JDBC format: `jdbc:postgresql://host/db?sslmode=require`, and place credentials in `DATABASE_USERNAME` and `DATABASE_PASSWORD`.

### Frontend (Railway → Frontend Service → Variables)
| Variable | Value / Example | Required |
|---|---|---|
| `VITE_API_BASE_URL` | `https://<backend-domain>` (build-time arg, no trailing slash) | Yes |
| `PORT` | Provided automatically by Railway | Auto |

> Note: `VITE_API_BASE_URL` is baked into the static JS bundle at **Docker build time**. Trigger a frontend **redeploy** whenever you change it.

---

## Exact Deploy Order
1. **Create Neon DB** (`legends-trump-cards` project, PostgreSQL 17, region close to Railway region). Copy JDBC URL, username, password.
2. **Deploy Backend Service** on Railway with `Root Directory: backend`, all backend env vars above, and `SEED_ENABLED=true` for the first boot (set `CORS_ALLOWED_ORIGINS` to a placeholder or leave empty until Step 3).
   - Flyway applies `V1`–`V10` automatically.
   - `SeedImportRunner` imports `2026_ODI_V1` (120 rows) into the single unified `LEGENDS` deck using PostgreSQL advisory lock `61012026` + SHA-256 deduplication.
   - Verify health: `GET https://<backend-domain>/actuator/health` → `{"status":"UP"}`.
   - Set `SEED_ENABLED=false` once import succeeds.
3. **Deploy Frontend Service** on Railway with `Root Directory: frontend` and `VITE_API_BASE_URL=https://<backend-domain>`.
4. **Update Backend CORS**: set `CORS_ALLOWED_ORIGINS=https://<frontend-domain>` and **redeploy Backend**.
5. **Run Smoke Tests** below.

---

## Smoke Test Checklist
1. **Health:** `GET https://<backend-domain>/actuator/health` returns `200 {"status":"UP"}` (no sensitive details exposed).
2. **Catalog:** Open `https://<frontend-domain>/collection` — verify cards load cleanly (note: prod shows **verified** legends only when `INCLUDE_UNVERIFIED=false`), no CORS error, no `BAT`/`BWL`/`FLD`/`EXP` bars, no Era dropdown.
3. **Solo Game:** Play a 5-card match on `/game/setup` (no deck selector) → pick a stat → verify opponent hidden before reveal, collision + 3D flip reveal, exact banner, tie pot, computer auto-call, reload recovery.
4. **Friend Room (two browsers — normal + Incognito):**
   - Host creates room → shares invite link (uses `window.location.origin`).
   - Guest joins → verify Host sees **Start Match →**, Guest sees waiting state.
   - Start match → verify both enter Match Centre, opponent card stays hidden, caller badge matches.
   - Leave from one tab → confirm warning modal appears, other player sees **"Opponent left. Room closed."** within a few seconds, closed room rejects further picks.
5. **SPA Fallback:** Directly open `https://<frontend-domain>/collection` and refresh (`F5`) → returns `index.html`, no 404.

---

## Operations, Rollback & Recovery
- **Logs:** Railway Dashboard → Service → **Deployments → View Logs**.
- **Rollback:** Railway → Service → **Deployments → Rollback** to previous healthy build. (Flyway migrations are forward-only; never edit applied migrations.)
- **Migration Failure Recovery:** Check `flyway_schema_history` in Neon SQL Editor:
  ```sql
  SELECT installed_rank, version, description, success, installed_on
  FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 10;
  ```
  If a migration failed cleanly mid-DDL, fix the cause, run `DELETE FROM flyway_schema_history WHERE success = false;`, and redeploy a corrected forward migration.
- **Seed Audit Check:**
  ```sql
  SELECT file_name, status, rows_seen, rows_updated, finished_at FROM import_audit ORDER BY id DESC LIMIT 10;
  SELECT d.code, COUNT(dc.legend_id) FROM decks d LEFT JOIN deck_cards dc ON d.id = dc.deck_id GROUP BY d.code;
  ```
- **Free-Tier / Cost Limits:** Keep `DB_POOL_MAX=8` and `DB_POOL_MIN=1` on Neon free tier so compute scales down during idle periods. Set `SEED_ENABLED=false` after initial seed so restarts are fast and zero-write.
