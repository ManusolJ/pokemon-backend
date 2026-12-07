-- =============================================================================
-- V27__team_optimistic_version.sql
-- Optimistic-lock counter for `team`.
--
-- A full update (PUT) sent from a team-builder draft carried whatever visibility
-- the draft was loaded with, so a team made private elsewhere in the meantime went
-- public again on the next save. Clients now send back the version they read and a
-- stale one is refused with 409.
--
-- The like-count trigger (V26) writes `like_count` only, so likes never bump it.
-- =============================================================================

ALTER TABLE team
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
