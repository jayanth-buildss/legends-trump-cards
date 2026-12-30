CREATE TABLE deck_cards (
    deck_id BIGINT NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
    legend_id BIGINT NOT NULL REFERENCES legends(id) ON DELETE CASCADE,
    sort_order INTEGER,
    PRIMARY KEY (deck_id, legend_id)
);

CREATE INDEX idx_deck_cards_legend ON deck_cards (legend_id);

CREATE TABLE games (
    id UUID PRIMARY KEY,
    opponent_type VARCHAR(20) NOT NULL,
    difficulty VARCHAR(20),
    cards_each INTEGER NOT NULL,
    deck_id BIGINT NOT NULL REFERENCES decks(id),
    game_seed BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    current_turn_player_id UUID,
    tie_pot_card_count INTEGER NOT NULL DEFAULT 0,
    round_limit INTEGER,
    round_count INTEGER NOT NULL DEFAULT 0,
    winner_player_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_games_opponent_type CHECK (opponent_type IN ('COMPUTER', 'FRIEND')),
    CONSTRAINT chk_games_difficulty CHECK (difficulty IS NULL OR difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_games_cards_each CHECK (cards_each IN (5, 10, 15, 25, 50)),
    CONSTRAINT chk_games_status CHECK (status IN ('PLAYING', 'COMPLETED', 'ABANDONED'))
);

CREATE TABLE game_players (
    id UUID PRIMARY KEY,
    game_id UUID NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    display_name VARCHAR(80) NOT NULL,
    player_type VARCHAR(20) NOT NULL,
    seat_number SMALLINT NOT NULL,
    card_count INTEGER NOT NULL DEFAULT 0,
    guest_token_hash VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (game_id, seat_number),
    CONSTRAINT chk_game_players_type CHECK (player_type IN ('HUMAN', 'COMPUTER'))
);

ALTER TABLE games
    ADD CONSTRAINT fk_games_winner FOREIGN KEY (winner_player_id) REFERENCES game_players(id),
    ADD CONSTRAINT fk_games_current_turn FOREIGN KEY (current_turn_player_id) REFERENCES game_players(id);

CREATE TABLE game_cards (
    id BIGSERIAL PRIMARY KEY,
    game_id UUID NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    player_id UUID NOT NULL REFERENCES game_players(id) ON DELETE CASCADE,
    legend_id BIGINT NOT NULL REFERENCES legends(id),
    deck_position INTEGER NOT NULL,
    in_tie_pot BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (game_id, player_id, deck_position)
);

CREATE INDEX idx_game_cards_game_player ON game_cards (game_id, player_id, deck_position);

CREATE TABLE game_rounds (
    id BIGSERIAL PRIMARY KEY,
    game_id UUID NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    round_number INTEGER NOT NULL,
    caller_player_id UUID NOT NULL REFERENCES game_players(id),
    picked_stat VARCHAR(30) NOT NULL,
    player_card_id BIGINT NOT NULL REFERENCES game_cards(id),
    opponent_card_id BIGINT NOT NULL REFERENCES game_cards(id),
    player_value NUMERIC(12, 2),
    opponent_value NUMERIC(12, 2),
    winner_player_id UUID REFERENCES game_players(id),
    tie BOOLEAN NOT NULL DEFAULT FALSE,
    cards_transferred INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (game_id, round_number)
);
