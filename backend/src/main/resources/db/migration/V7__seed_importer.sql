CREATE TABLE editions (
    edition_code VARCHAR(40) PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    version VARCHAR(20) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO editions (edition_code, name, version, active)
VALUES ('2026_ODI_V1', '2026 ODI Edition', '1', TRUE)
ON CONFLICT (edition_code) DO NOTHING;

ALTER TABLE legends ADD COLUMN IF NOT EXISTS external_id VARCHAR(200);
UPDATE legends SET external_id = LOWER(REGEXP_REPLACE(TRIM(name) || '-' || TRIM(country), '[^a-zA-Z0-9]+', '-', 'g'))
WHERE external_id IS NULL;
ALTER TABLE legends ALTER COLUMN external_id SET NOT NULL;
ALTER TABLE legends ALTER COLUMN external_id SET DEFAULT ('legacy-' || substr(gen_random_uuid()::text, 1, 36));
CREATE UNIQUE INDEX uq_legends_external_id ON legends (external_id);

ALTER TABLE legend_stats ADD COLUMN IF NOT EXISTS formula_version VARCHAR(20);
UPDATE legend_stats SET formula_version = '1.0' WHERE formula_version IS NULL;
ALTER TABLE legend_stats ALTER COLUMN formula_version SET NOT NULL;
ALTER TABLE legend_stats ALTER COLUMN formula_version SET DEFAULT '1.0';
ALTER TABLE legend_stats ALTER COLUMN catches DROP NOT NULL;

CREATE TABLE legend_ratings (
    legend_id BIGINT PRIMARY KEY REFERENCES legends(id) ON DELETE CASCADE,
    edition_code VARCHAR(40) NOT NULL REFERENCES editions(edition_code),
    formula_version VARCHAR(20) NOT NULL,
    batting_rating INTEGER NOT NULL CHECK (batting_rating BETWEEN 0 AND 100),
    bowling_rating INTEGER NOT NULL CHECK (bowling_rating BETWEEN 0 AND 100),
    fielding_rating INTEGER NOT NULL CHECK (fielding_rating BETWEEN 0 AND 100),
    experience_rating INTEGER NOT NULL CHECK (experience_rating BETWEEN 0 AND 100),
    overall_rating INTEGER NOT NULL CHECK (overall_rating BETWEEN 0 AND 100),
    rated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE import_audit (
    id BIGSERIAL PRIMARY KEY,
    edition_code VARCHAR(40) REFERENCES editions(edition_code),
    file_name VARCHAR(255) NOT NULL,
    sha256 CHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRY_RUN', 'SUCCESS', 'SKIPPED', 'FAILED')),
    rows_seen INTEGER NOT NULL DEFAULT 0,
    rows_inserted INTEGER NOT NULL DEFAULT 0,
    rows_updated INTEGER NOT NULL DEFAULT 0,
    rows_unchanged INTEGER NOT NULL DEFAULT 0,
    diff_json TEXT,
    error_message TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMPTZ,
    UNIQUE (edition_code, file_name, sha256)
);

CREATE TABLE deck_seed_metadata (
    deck_code VARCHAR(40) PRIMARY KEY REFERENCES decks(code),
    edition_code VARCHAR(40) NOT NULL REFERENCES editions(edition_code),
    csv_file VARCHAR(255),
    sha256 CHAR(64),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
