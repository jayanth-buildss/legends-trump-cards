ALTER TABLE rooms
    ADD COLUMN IF NOT EXISTS deck_code VARCHAR(50),
    ADD COLUMN IF NOT EXISTS difficulty VARCHAR(20),
    ADD COLUMN IF NOT EXISTS rematch_of_game_id UUID;

ALTER TABLE rooms
    DROP CONSTRAINT IF EXISTS chk_rooms_status,
    ADD CONSTRAINT chk_rooms_status CHECK (status IN ('WAITING', 'READY', 'PLAYING', 'COMPLETED', 'EXPIRED', 'REMATCH'));

ALTER TABLE room_players
    ADD COLUMN IF NOT EXISTS ready BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS reconnected_at TIMESTAMPTZ;

ALTER TABLE room_players
    DROP CONSTRAINT IF EXISTS chk_room_players_connection_status,
    ADD CONSTRAINT chk_room_players_connection_status CHECK (connection_status IN ('CONNECTED', 'DISCONNECTED'));

ALTER TABLE game_players
    DROP CONSTRAINT IF EXISTS chk_game_players_type,
    ADD CONSTRAINT chk_game_players_type CHECK (player_type IN ('HUMAN', 'COMPUTER', 'GUEST', 'FRIEND'));

CREATE INDEX IF NOT EXISTS idx_rooms_status_updated ON rooms(status, updated_at);
CREATE INDEX IF NOT EXISTS idx_room_players_room_role ON room_players(room_id, role);
CREATE INDEX IF NOT EXISTS idx_room_players_room_connection ON room_players(room_id, connection_status);
CREATE INDEX IF NOT EXISTS idx_games_room_friend ON games(opponent_type, status);
