CREATE TABLE rooms (
    id UUID PRIMARY KEY,
    room_code VARCHAR(12) NOT NULL UNIQUE,
    host_player_id UUID,
    cards_each INTEGER NOT NULL,
    deck_id BIGINT REFERENCES decks(id),
    status VARCHAR(20) NOT NULL,
    game_id UUID REFERENCES games(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_rooms_cards_each CHECK (cards_each IN (5, 10, 15, 25, 50)),
    CONSTRAINT chk_rooms_status CHECK (status IN ('WAITING', 'READY', 'PLAYING', 'COMPLETED', 'EXPIRED'))
);

CREATE TABLE room_players (
    id UUID PRIMARY KEY,
    room_id UUID NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
    display_name VARCHAR(80),
    guest_token_hash VARCHAR(128) NOT NULL,
    role VARCHAR(20) NOT NULL,
    connection_status VARCHAR(20) NOT NULL,
    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at TIMESTAMPTZ,
    UNIQUE (room_id, guest_token_hash),
    CONSTRAINT chk_room_players_role CHECK (role IN ('HOST', 'GUEST')),
    CONSTRAINT chk_room_players_connection_status CHECK (connection_status IN ('CONNECTED', 'DISCONNECTED'))
);

ALTER TABLE rooms
    ADD CONSTRAINT fk_rooms_host FOREIGN KEY (host_player_id) REFERENCES room_players(id);
