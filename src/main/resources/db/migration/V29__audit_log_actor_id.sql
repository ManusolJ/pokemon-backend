-- =============================================================================
-- V29__audit_log_actor_id.sql
-- Stable identity of who performed an audited action.
--
-- `audit_log` named its actor by username only. Usernames change, and once an
-- account is tombstoned its name can be registered again, so a row could point
-- at the wrong person or at nobody. `actor_id` records the account's id, which
-- is never reused.
--
-- Deliberately not a foreign key: the id has to outlive hard deletes and the
-- monthly purge of tombstoned accounts, which ON DELETE SET NULL would erase and
-- a plain reference would block. Existing rows stay NULL; matching them to
-- accounts by username would be the very guess this column removes.
-- =============================================================================

ALTER TABLE audit_log
    ADD COLUMN actor_id BIGINT;

CREATE INDEX idx_audit_log_actor_id ON audit_log(actor_id);
