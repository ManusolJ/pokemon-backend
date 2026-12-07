package com.poketeambuilder.integration;

import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto;

import com.poketeambuilder.services.stats.SearchMissRecorder;
import com.poketeambuilder.services.stats.UsageStatsQueryService;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the stats and missed-search SQL, which is native Postgres, against the real schema.
 */
class UsageStatsIntegrationTest extends PostgresTestBase {

    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Counts users, today's registrations and signed-in activity")
    void countsUsersAndActivity() {
        long ash = user("ash", false);
        user("misty", false);
        user("gary", true);
        session(ash);
        session(ash);

        UsageStatsDto stats = new UsageStatsQueryService(jdbcTemplate).stats(7);

        assertThat(stats.totals().users()).isEqualTo(2);
        assertThat(stats.daily()).hasSize(7);
        assertThat(stats.daily().getLast().registrations()).isEqualTo(3);
        assertThat(stats.activeUsers1d()).isEqualTo(1);
        assertThat(stats.activeUsers7d()).isEqualTo(1);
        assertThat(stats.topPokemon()).isEmpty();
    }

    @Test
    @DisplayName("Missed searches count per normalised term and are listed most-missed first")
    void missedSearchesAreCountedPerTerm() {
        SearchMissRecorder recorder = new SearchMissRecorder(jdbcTemplate);
        recorder.record("Pokemon", "Pikachuu");
        recorder.record("Pokemon", "  pikachuu ");
        recorder.record("Move", "flamethrowr");

        UsageStatsDto stats = new UsageStatsQueryService(jdbcTemplate).stats(30);

        assertThat(stats.missedSearches())
                .extracting(UsageStatsDto.MissedSearch::term, UsageStatsDto.MissedSearch::count)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("pikachuu", 2L),
                        org.assertj.core.groups.Tuple.tuple("flamethrowr", 1L));
        assertThat(recorder.purgeStale()).isZero();
    }

    private long user(String name, boolean deleted) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO app_user (username, email, password_hash, deleted_at)
                VALUES (?, ?, 'x', CASE WHEN ? THEN NOW() END) RETURNING id""",
                Long.class, name, name + "@test.local", deleted);
    }

    private void session(long userId) {
        jdbcTemplate.update("""
                INSERT INTO refresh_token (token_hash, user_id, family_id, expires_at)
                VALUES (?, ?, ?, LOCALTIMESTAMP + INTERVAL '7 days')""",
                UUID.randomUUID().toString().replace("-", ""), userId, UUID.randomUUID());
    }
}
