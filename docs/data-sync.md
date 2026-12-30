# Data & Seed Sync (`2026_ODI_V1`)

Player data is strictly data-driven. Never hardcode player rosters in Java or React, and never guess career statistics.

## Seed Files
Located in `backend/src/main/resources/data/seed/`:
- `legend-core-60.csv` (60 rows)
- `era-stars-60.csv` (60 rows)
- Imported together into the single unified deck **`LEGENDS`** (120 rows, edition `2026_ODI_V1`). Legacy rows are preserved safely by forward migration `V9__single_legends_deck.sql`.

## Identifiers & Editions
- **`external_id`**: deterministic slug derived from `name-country` (lowercase, non-alphanumerics replaced with `-`), e.g. `virat-kohli-india`.
- **Edition**: `2026_ODI_V1` stored in `editions`, linked from `legend_ratings` and `deck_seed_metadata`.
- **Deduplication**: `import_audit` records `(edition_code, file_name, sha256)`. Re-running the same unchanged CSV skips it safely. Real imports serialize using PostgreSQL advisory lock `61012026`.

## Running the Importer Locally
Disabled by default. Run explicitly when needed:
```powershell
Set-Location backend
$env:SEED_ENABLED="true"
.\gradlew.bat bootRun --args="--spring.profiles.active=dev"
```
Unset `SEED_ENABLED` after importing.

## Verification Gate
- A row is marked `verified = true` only when the CSV marks `verified=true` **and** `CsvSeedValidator.isComplete(row)` passes (required `source_url`, `stats_as_of`, batting avg, strike rate, catches, plus bowling avg/economy for bowlers/all-rounders).
- Production/default runs keep `app.catalog.include-unverified=false`.
- Dev runs (`application-dev.yml`) set `app.catalog.include-unverified=true` and local CORS origins for local inspection and playtests.
- Base/prod runs (`application.properties`) keep `app.catalog.include-unverified=false` and empty fail-closed `app.cors.allowed-origins`.
- Rating formula is `1.1` (`StatRegistry.FORMULA_VERSION`). Advisory lock `61012026` runs on PostgreSQL and fails loudly if lock acquisition errors.

## Updating / Retiring Players Safely
- **Update stats:** edit the CSV row with updated `source_url` and `stats_as_of` (SHA-256 changes, importer re-runs and upserts by `external_id`).
- **Retire a player:** set `legends.active = false`. **Never** hard-delete a legend referenced by `deck_cards` or `game_cards`.
- **Future sync without release:** the same `SeedImportService` pipeline can run against external object storage or an admin-triggered job reusing `CsvSeedValidator` + `StatRegistry` + `import_audit`.
