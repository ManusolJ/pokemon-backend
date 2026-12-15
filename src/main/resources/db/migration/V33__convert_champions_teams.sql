-- =============================================================================
-- V33__convert_champions_teams.sql
-- Fits teams already tagged with a Champions format to Champions rules.
--
-- Formats could be picked before the builder followed each game's rules, so a
-- Champions team may still hold Scarlet/Violet values: EVs, any level, a Tera
-- type, IVs below 31. Saving such a team is now refused. This converts them the
-- way the builder does when a team switches to Champions:
--   * EVs become Stat Points, (EV + 4) / 8 rounded down, at most 32. A legal
--     EV spread always comes to 66 points or fewer.
--   * Level 50, every IV 31, no Tera type.
-- Spreads that already fit Champions (at most 32 per stat, 66 in all) are taken
-- to be Stat Points and left as they are. Converted teams get a new version, so
-- a builder draft opened before this runs is refused as stale instead of
-- writing the old values back.
-- =============================================================================

CREATE TEMPORARY TABLE champions_slot ON COMMIT DROP AS
SELECT tp.id, tp.team_id,
       GREATEST(tp.ev_hp, tp.ev_atk, tp.ev_def, tp.ev_sp_atk, tp.ev_sp_def, tp.ev_speed) > 32
       OR tp.ev_hp + tp.ev_atk + tp.ev_def + tp.ev_sp_atk + tp.ev_sp_def + tp.ev_speed > 66 AS holds_evs,
       tp.level <> 50
       OR tp.tera_type_id IS NOT NULL
       OR LEAST(tp.iv_hp, tp.iv_atk, tp.iv_def, tp.iv_sp_atk, tp.iv_sp_def, tp.iv_speed) < 31 AS needs_fit
FROM team_pokemon tp
JOIN team t ON t.id = tp.team_id
JOIN game_format f ON f.id = t.format_id
WHERE f.game = 'CHAMPIONS';

UPDATE team_pokemon tp
SET ev_hp     = LEAST(32, (tp.ev_hp + 4) / 8)     * SIGN(tp.ev_hp),
    ev_atk    = LEAST(32, (tp.ev_atk + 4) / 8)    * SIGN(tp.ev_atk),
    ev_def    = LEAST(32, (tp.ev_def + 4) / 8)    * SIGN(tp.ev_def),
    ev_sp_atk = LEAST(32, (tp.ev_sp_atk + 4) / 8) * SIGN(tp.ev_sp_atk),
    ev_sp_def = LEAST(32, (tp.ev_sp_def + 4) / 8) * SIGN(tp.ev_sp_def),
    ev_speed  = LEAST(32, (tp.ev_speed + 4) / 8)  * SIGN(tp.ev_speed)
FROM champions_slot cs
WHERE cs.id = tp.id AND cs.holds_evs;

UPDATE team_pokemon tp
SET level = 50,
    tera_type_id = NULL,
    iv_hp = 31, iv_atk = 31, iv_def = 31, iv_sp_atk = 31, iv_sp_def = 31, iv_speed = 31
FROM champions_slot cs
WHERE cs.id = tp.id AND (cs.holds_evs OR cs.needs_fit);

UPDATE team
SET version = version + 1
WHERE id IN (SELECT team_id FROM champions_slot WHERE holds_evs OR needs_fit);
