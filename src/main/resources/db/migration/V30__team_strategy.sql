-- =============================================================================
-- V30__team_strategy.sql
-- Free-form write-up of how a team is played, in Markdown.
--
-- Rendered on the client, which escapes raw HTML, so the column stores the text
-- exactly as written. The bound matches the API's limit; Java counts UTF-16
-- units and char_length counts code points, so any text the API accepts fits.
-- =============================================================================

ALTER TABLE team
    ADD COLUMN strategy TEXT,
    ADD CONSTRAINT chk_team_strategy_length CHECK (char_length(strategy) <= 10000);
