CREATE TABLE legends (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    country VARCHAR(80) NOT NULL,
    role VARCHAR(40) NOT NULL,
    era VARCHAR(20) NOT NULL,
    rarity VARCHAR(20) NOT NULL,
    image_url TEXT,
    source_url TEXT,
    stats_as_of DATE,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_legends_era CHECK (era IN ('2000S', '2010S', '2020S', 'CULT_HERO', 'RISING_STAR')),
    CONSTRAINT chk_legends_rarity CHECK (rarity IN ('CLASSIC', 'RARE', 'EPIC', 'LEGEND'))
);

CREATE UNIQUE INDEX uq_legends_name_country ON legends (LOWER(name), LOWER(country));
CREATE INDEX idx_legends_country ON legends (country);
CREATE INDEX idx_legends_role ON legends (role);
CREATE INDEX idx_legends_era ON legends (era);
CREATE INDEX idx_legends_rarity ON legends (rarity);
CREATE INDEX idx_legends_verified ON legends (verified);

CREATE TABLE legend_stats (
    legend_id BIGINT PRIMARY KEY REFERENCES legends(id) ON DELETE CASCADE,
    matches INTEGER NOT NULL CHECK (matches >= 0),
    runs INTEGER NOT NULL CHECK (runs >= 0),
    batting_average NUMERIC(6, 2) NOT NULL CHECK (batting_average >= 0),
    strike_rate NUMERIC(7, 2) NOT NULL CHECK (strike_rate >= 0),
    hundreds INTEGER NOT NULL CHECK (hundreds >= 0),
    highest_score INTEGER NOT NULL CHECK (highest_score >= 0),
    wickets INTEGER NOT NULL CHECK (wickets >= 0),
    bowling_average NUMERIC(6, 2) CHECK (bowling_average >= 0),
    economy NUMERIC(5, 2) CHECK (economy >= 0),
    catches INTEGER NOT NULL CHECK (catches >= 0),
    batting_rating INTEGER NOT NULL CHECK (batting_rating BETWEEN 0 AND 100),
    bowling_rating INTEGER NOT NULL CHECK (bowling_rating BETWEEN 0 AND 100),
    fielding_rating INTEGER NOT NULL CHECK (fielding_rating BETWEEN 0 AND 100),
    experience_rating INTEGER NOT NULL CHECK (experience_rating BETWEEN 0 AND 100),
    overall_rating INTEGER NOT NULL CHECK (overall_rating BETWEEN 0 AND 100)
);

CREATE TABLE decks (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
