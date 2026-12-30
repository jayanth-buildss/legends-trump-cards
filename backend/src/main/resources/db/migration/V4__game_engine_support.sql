ALTER TABLE legends
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX idx_legends_active_verified ON legends (active, verified);
CREATE INDEX idx_games_status_created ON games (status, created_at);
CREATE INDEX idx_game_rounds_game_winner ON game_rounds (game_id, winner_player_id);

ALTER TABLE game_cards
    ALTER COLUMN player_id DROP NOT NULL;

ALTER TABLE game_rounds
    ADD COLUMN idempotency_key VARCHAR(128);

CREATE UNIQUE INDEX uq_game_rounds_idempotency
    ON game_rounds (game_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;
