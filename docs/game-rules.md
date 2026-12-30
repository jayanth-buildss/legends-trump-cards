# Game Rules & Rating Formula (`v1.0`)

## Match Setup
- **Allowed `cardsEach`:** `5`, `10`, `15`, `25`, `50`.
- **Decks:** `LEGEND_CORE` (60), `ERA_STARS` (60), `ALL_2026_ODI` (120). A 50-card match requires `ALL_2026_ODI` (100 cards total).
- **Eligibility:**
  - Production/default (`app.catalog.include-unverified=false`): verified, active legends only.
  - Development (`--spring.profiles.active=dev`): complete unverified rows are allowed for local playtests.

## ODI Comparable Stats
| Stat | API key | Format | Direction | Notes |
|---|---|---|---|---|
| Matches | `matches` | Integer with commas | Higher wins | |
| Runs | `runs` | Integer with commas | Higher wins | |
| Batting Avg | `battingAverage` | 2 decimals | Higher wins | |
| Strike Rate | `strikeRate` | 2 decimals | Higher wins | |
| Hundreds | `hundreds` | Integer | Higher wins | |
| Highest Score | `highestScore` | Integer | Higher wins | |
| Wickets | `wickets` | Integer | Higher wins | |
| Bowling Avg | `bowlingAverage` | 2 decimals or `N/Q` | **Lower wins** | `null` loses to qualified value; `null` vs `null` ties |
| Economy | `economy` | 2 decimals or `N/Q` | **Lower wins** | `null` loses to qualified value; `null` vs `null` ties |
| Catches | `catches` | Integer | Higher wins | Null-safe |

## Tie Pot & Turn Ownership
- On a **tie**, both played cards move into the tie pot (`in_tie_pot = true`, `tiePotCardCount += 2`). The caller keeps the turn for the next round.
- On a **win**, the winner receives both played cards **plus all cards in the tie pot**, appended to the bottom of their deck, and calls the next round.
- Match ends when either player has `0` active cards.
- The server enforces turn ownership strictly: calling `POST /api/games/{id}/rounds/{n}/pick` during the computer's turn returns `409 Conflict`.

## AI Difficulty Tiers
- **`EASY`**: picks randomly among usable (non-null) stats on the computer's card.
- **`MEDIUM`**: picks the stat mapped to the computer's strongest rating ~75% of the time, random otherwise.
- **`HARD`**: always picks the stat mapped to the computer's strongest rating (`battingRating` for batting/matches, `bowlingRating` for wickets/avg/economy, `fieldingRating` for catches).

## Rating Formula `v1.0` (`StatRegistry.java`)
All sub-ratings are clamped to `0–100` and rounded to the nearest integer:
- **Batting** (gate: `matches >= 25 && runs >= 1000`, else `0`):
  `40 * min(1, runs/18000) + 25 * min(1, batAvg/60) + 20 * min(1, SR/110) + 15 * min(1, hundreds/50)`
- **Bowling** (gate: `matches >= 25 && wickets >= 50` and non-null avg/econ, else `0`):
  `55 * min(1, wickets/300) + 25 * (1 - min(1, bwlAvg/50)) + 20 * (1 - min(1, econ/7))`
- **Fielding** (gate: `matches >= 25` and non-null catches, else `0`):
  `30 * min(1, matches/350) + 70 * min(1, catches/400)`
- **Experience**: `100 * min(1, matches/350)`
- **Overall**: `0.35 * batting + 0.25 * bowling + 0.20 * fielding + 0.20 * experience`

### Worked Examples
- **Sanath Jayasuriya** (`445m, 13430r, 32.36 avg, 91.21 SR, 28 100s, 323w, 36.75 bwl, 4.79 econ, 123c`): BAT `68`, BWL `68`, FLD `52`, EXP `100` → **OVR `71` (`RARE`)**
- **Andrew Flintoff** (`141m, 3394r, 32.01 avg, 88.82 SR, 3 100s, 169w, 24.38 bwl, 4.39 econ, 47c`): BAT `38`, BWL `51`, FLD `20`, EXP `40` → **OVR `38` (`CLASSIC`)**

## Rarity Thresholds
- `LEGEND`: `overall >= 85`
- `EPIC`: `78 <= overall <= 84`
- `RARE`: `70 <= overall <= 77`
- `CLASSIC`: `overall <= 69`
