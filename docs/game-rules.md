# Game Rules & Rating Formula (`v1.1`)

## Match Setup
- **Allowed `cardsEach`:** `5`, `10`, `15`, `25`, `50`.
- **Decks:** `LEGEND_CORE` (60), `ERA_STARS` (60), `ALL_2026_ODI` (120). A 50-card match requires `ALL_2026_ODI` (100 cards total).
- **Eligibility:**
  - Production/default (`app.catalog.include-unverified=false`): verified, active legends only.
  - Development (`--spring.profiles.active=dev`, configured solely in `application-dev.yml`): complete unverified rows are allowed for local playtests.

## ODI Comparable Stats
| Stat | API key | Format | Direction | Notes |
|---|---|---|---|---|
| Matches | `matches` | Integer with commas | Higher wins | |
| Runs | `runs` | Integer with commas | Higher wins | |
| Batting Avg | `battingAverage` | 2 decimals | Higher wins | |
| Strike Rate | `strikeRate` | 2 decimals | Higher wins | |
| Hundreds | `hundreds` | Integer | Higher wins | |
| Highest Score | `highestScore` | Integer (`*` if not out) | Higher wins | Tie-breaker: **`183*` beats `183`** |
| Wickets | `wickets` | Integer | Higher wins | |
| Bowling Avg | `bowlingAverage` | 2 decimals or `N/Q` | **Lower wins** | `null` loses to qualified; `null` vs `null` ties |
| Economy | `economy` | 2 decimals or `N/Q` | **Lower wins** | `null` loses to qualified; `null` vs `null` ties |
| Catches | `catches` | Integer | Higher wins | Null-safe |

## Tie Pot & Turn Ownership
- On a **tie**, both played cards move into the tie pot (`in_tie_pot = true`, `tiePotCardCount += 2`). The caller keeps the turn for the next round.
- On a **win**, the winner receives both played cards **plus all cards in the tie pot**, appended to the bottom of their deck, and calls the next round.
- Match ends when either player has `0` active cards.
- The server enforces turn ownership strictly: calling `POST /api/games/{id}/rounds/{n}/pick` during the computer's turn returns `409 Conflict`.
- On solo computer turns, the client auto-calls `POST /api/games/{id}/rounds/{n}/computer-turn` after a short suspense animation (manual button remains as fallback).

## AI Difficulty Tiers (`ComputerOpponent.java`)
Single shared AI path — **never peeks** at the opponent's hidden current card:
- **`EASY`**: picks randomly among usable (non-null) stats on the computer's card.
- **`MEDIUM`**: computes win-rate percentile against the reference deck using `StatComparator` (unqualified bowling avg/economy = `0.0`), picking randomly among the top 3 stats.
- **`HARD`**: computes win-rate percentile against **remaining unseen deck cards** (excluding cards already seen in resolved rounds) and always picks the highest percentile stat.

## Rating Formula `v1.1` (`StatRegistry.java`)
Uses smooth `sqrt` volume scaling, realistic ODI career anchors, and sub-ratings clamped to **`15–99`**:
- **Batting (`BAT`)**: if `matches < 15 || runs < 300`, capped `15–38`. Else:
  `15 + 84 * (0.22 * sqrt(min(1, m/220)) + 0.78) * (0.36 * sqrt(min(1, runs/13000)) + 0.30 * clamp01((avg-10)/42) + 0.19 * clamp01((sr-62)/43) + 0.15 * sqrt(min(1, 100s/32)))`
- **Bowling (`BWL`)**: if `wickets < 25` or null avg/econ, capped **`15–32`**. Else:
  `15 + 84 * (0.16 * sqrt(min(1, m/110)) + 0.84) * (0.42 * sqrt(min(1, w/240)) + 0.34 * clamp01((44-bwlAvg)/23) + 0.24 * clamp01((6.2-econ)/2.4))`
- **Fielding (`FLD`)**: `15 + 82 * (0.66 * sqrt(min(1, catches/220)) + 0.34 * sqrt(min(1, m/240)))` (capped `15–97`)
- **Experience (`EXP`)**: `15 + 84 * sqrt(min(1, m/320))`
- **Overall (`RATING`)** — role-aware best-discipline + synergy:
  - `BATTER`: `0.60 * BAT + 0.15 * FLD + 0.19 * EXP + 0.06 * BWL`
  - `BOWLER`: `0.64 * BWL + 0.13 * FLD + 0.17 * EXP + 0.06 * BAT`
  - `WICKETKEEPER_BATTER`: `0.52 * BAT + 0.28 * FLD + 0.20 * EXP`
  - `ALL_ROUNDER`: `0.50 * max(BAT, BWL) + 0.28 * min(BAT, BWL) + 0.07 * FLD + 0.15 * EXP`

### Worked Examples (`2026_ODI_V1`, 120 rows)
- **Virat Kohli** (`BATTER`): `BAT 95, BWL 18, FLD 91, EXP 99` → **91 (`LEGEND`)**
- **Muttiah Muralitharan** (`BOWLER`): `BWL 95` → **90 (`LEGEND`)**
- **Shaun Pollock** (`ALL_ROUNDER`): `BAT 52, BWL 95, FLD 81, EXP 97` → **82 (`EPIC`)**
- **Sanath Jayasuriya** (`ALL_ROUNDER`): `BAT 81, BWL 71, FLD 83, EXP 99` → **81 (`EPIC`)**
- **Andrew Flintoff** (`ALL_ROUNDER`): `BAT 56, BWL 84, FLD 61, EXP 71` → **73 (`RARE`)**
- **Abdul Razzaq** (`ALL_ROUNDER`): `BAT 57, BWL 78, FLD 64, EXP 91` → **73 (`RARE`)**
- **Jasprit Bumrah** (`BOWLER`): `BWL 81` → **70 (`RARE`)**
- **Hardik Pandya** (`ALL_ROUNDER`): **54 (`CLASSIC`)**

**Distribution across 120 CSV rows:** `LEGEND: 10`, `EPIC: 21`, `RARE: 43`, `CLASSIC: 46`.

## Rarity Thresholds
- `LEGEND`: `overall >= 85`
- `EPIC`: `78 <= overall <= 84`
- `RARE`: `70 <= overall <= 77`
- `CLASSIC`: `overall <= 69`
