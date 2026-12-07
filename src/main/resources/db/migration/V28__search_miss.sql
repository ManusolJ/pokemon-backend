-- =============================================================================
-- V28__search_miss.sql
-- Catalog searches that found nothing, counted per term.
--
-- Shows which names people look for and don't find (typos, Spanish names,
-- missing forms), to steer search improvements. Only the normalised term and a
-- counter are kept: no user, IP or session. Rows unseen for 90 days are purged.
-- =============================================================================

CREATE TABLE search_miss (
    resource    VARCHAR(20) NOT NULL,
    term        VARCHAR(50) NOT NULL,
    miss_count  INTEGER     NOT NULL DEFAULT 1,
    first_seen  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (resource, term)
);

CREATE INDEX idx_search_miss_last_seen ON search_miss(last_seen);
