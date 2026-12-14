-- =============================================================================
-- V31__game_formats.sql
-- Formats a team can be built for: a game, a battle style and a regulation.
--
-- A team with no format is a "Free build" and follows no rules, which is how
-- every team worked before this migration. Whether a format is upcoming,
-- current or outdated comes from its dates and is not stored. Formats are
-- never deleted, so a team's format_id always points at a row.
-- =============================================================================

CREATE TABLE game_format (
    id            SERIAL PRIMARY KEY,
    name          VARCHAR(80) NOT NULL UNIQUE,
    game          VARCHAR(16) NOT NULL CHECK (game IN ('SV', 'CHAMPIONS')),
    battle_style  VARCHAR(8)  NOT NULL CHECK (battle_style IN ('SINGLES', 'DOUBLES')),
    showdown_id   VARCHAR(80),
    starts_on     DATE,
    ends_on       DATE,
    version       BIGINT      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_game_format_dates CHECK (starts_on IS NULL OR ends_on IS NULL OR ends_on >= starts_on)
);

ALTER TABLE team
    ADD COLUMN format_id INTEGER REFERENCES game_format(id);

CREATE INDEX idx_team_format_id ON team(format_id);
