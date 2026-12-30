# Contributing to Legends Trump Cards

Thank you for contributing! Every change to `main` goes through a protected pull-request workflow.

## Branching & Pull Request Process
1. **Branch from `main`** using `feat/*`, `fix/*`, or `refactor/*` (direct pushes to `main` are blocked).
2. **Use Conventional Commits:** `feat: ...`, `fix: ...`, `docs: ...`, `test: ...`, `refactor: ...`.
3. **Open a Pull Request** targeting `main` and fill in the PR template.
4. **Required Review & Approvals:**
   - Approval from `@jayanth-buildss` (enforced via `.github/CODEOWNERS`) is required before merging.
   - New commits dismiss stale approvals and require re-approval.
   - All review conversations must be resolved before merge.
5. **Required CI Status Checks** (all must pass on the latest commit):
   - `Backend tests`
   - `Frontend build`
   - `Docker build & seed integrity`
6. **Merge Rules:**
   - Force pushes and deleting `main` are blocked.
   - Only the repository owner (`@jayanth-buildss`) can merge approved PRs.

## Local Verification Commands
Run all checks before opening or updating a PR:

### Backend (Java 21 / Spring Boot / PostgreSQL)
```powershell
Set-Location backend
.\gradlew.bat test
```

### Frontend (React 19 / TypeScript / Vite)
```powershell
Set-Location frontend
npm run lint
npm test
npm run build
```

## Code Conventions
- **Backend:**
  - Feature modules (`game`, `room`, `legend`, `seed`, `health`) separate `api/`, `application/`, `infrastructure/`, `domain/`, and `dto/`.
  - Keep JPA entities separate from API DTOs.
  - Add forward-only Flyway migrations (`V11__...sql`); never edit applied migrations.
  - Do not use `JdbcTemplate` in `game/` or `room/` runtime services.
  - Use tabs for indentation in Java.
- **Frontend:**
  - Feature-based folders (`home`, `game`, `room`, `collection`, `shared`).
  - Stat labels, formatting, and direction live in `src/features/shared/format/stats.ts`.
  - Respect `prefers-reduced-motion` for all animations.
  - No player photos, official team logos, or copyrighted jerseys.
