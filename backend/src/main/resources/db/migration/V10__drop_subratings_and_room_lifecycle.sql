-- Forward-only migration: drop BAT/BWL/FLD/EXP sub-ratings and add room leave/presence lifecycle columns.
ALTER TABLE legend_stats
    DROP COLUMN IF EXISTS batting_rating,
    DROP COLUMN IF EXISTS bowling_rating,
    DROP COLUMN IF EXISTS fielding_rating,
    DROP COLUMN IF EXISTS experience_rating;

ALTER TABLE legend_ratings
    DROP COLUMN IF EXISTS batting_rating,
    DROP COLUMN IF EXISTS bowling_rating,
    DROP COLUMN IF EXISTS fielding_rating,
    DROP COLUMN IF EXISTS experience_rating;

ALTER TABLE rooms
    ADD COLUMN IF NOT EXISTS closed_reason VARCHAR(64),
    ADD COLUMN IF NOT EXISTS closed_by_role VARCHAR(16),
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ;

ALTER TABLE rooms
    DROP CONSTRAINT IF EXISTS chk_rooms_status,
    ADD CONSTRAINT chk_rooms_status CHECK (status IN ('WAITING', 'READY', 'PLAYING', 'COMPLETED', 'EXPIRED', 'REMATCH', 'CLOSED', 'ABANDONED'));

ALTER TABLE room_players
    DROP CONSTRAINT IF EXISTS chk_room_players_connection_status,
    ADD CONSTRAINT chk_room_players_connection_status CHECK (connection_status IN ('CONNECTED', 'DISCONNECTED', 'LEFT'));
