package com.poketeambuilder.services.stats;

import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto;
import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto.Totals;
import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto.DailyCounts;
import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto.MissedSearch;
import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto.PokemonUsage;

import java.sql.Timestamp;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Counts site usage straight from the app's tables: registrations, teams, likes, signed-in
 * activity, the most used Pokémon and searches that found nothing. Nothing is tracked in the
 * browser for this, so ad blockers don't skew it and no consent is needed.
 */
@Service
@Transactional(readOnly = true)
public class UsageStatsQueryService {

    public static final int MAX_DAYS = 90;

    private static final int TOP_POKEMON = 10;
    private static final int TOP_MISSED_SEARCHES = 20;

    private static final String TOTALS = """
            SELECT
              (SELECT count(*) FROM app_user WHERE deleted_at IS NULL) AS users,
              (SELECT count(*) FROM team) AS teams,
              (SELECT count(*) FROM team WHERE is_public) AS public_teams,
              (SELECT count(*) FROM team_like) AS likes""";

    private static final String PER_DAY = """
            SELECT (created_at AT TIME ZONE 'UTC')::date AS day, count(*) AS n
            FROM %s WHERE created_at >= ? GROUP BY 1""";

    // refresh_token.created_at has no time zone and is written with the database's NOW(), so it
    // is compared against LOCALTIMESTAMP rather than an instant from the JVM.
    private static final String ACTIVE_USERS = """
            SELECT count(DISTINCT user_id) FROM refresh_token
            WHERE created_at >= LOCALTIMESTAMP - make_interval(hours => ?)""";

    private static final String TEAMS_EDITED = """
            SELECT count(*) FROM team
            WHERE updated_at >= ? AND updated_at > created_at + INTERVAL '1 minute'""";

    private static final String TOP_POKEMON_SQL = """
            SELECT p.id, p.name, count(DISTINCT tp.team_id) AS teams
            FROM team_pokemon tp JOIN pokemon p ON p.id = tp.pokemon_id
            GROUP BY p.id, p.name
            ORDER BY teams DESC, p.id
            LIMIT ?""";

    private static final String MISSED_SEARCHES = """
            SELECT resource, term, miss_count, last_seen FROM search_miss
            WHERE last_seen >= ?
            ORDER BY miss_count DESC, last_seen DESC
            LIMIT ?""";

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public UsageStatsQueryService(JdbcTemplate jdbcTemplate) {
        this(jdbcTemplate, Clock.systemUTC());
    }

    UsageStatsQueryService(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    /** Usage over the last {@code days} days (1 to {@link #MAX_DAYS}), today included. */
    public UsageStatsDto stats(int days) {
        if (days < 1 || days > MAX_DAYS) {
            throw new IllegalArgumentException("days must be between 1 and " + MAX_DAYS);
        }
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        LocalDate firstDay = today.minusDays(days - 1L);
        Timestamp since = Timestamp.from(firstDay.atStartOfDay(ZoneOffset.UTC).toInstant());

        Totals totals = jdbcTemplate.queryForObject(TOTALS, (rs, i) -> new Totals(
                rs.getLong("users"), rs.getLong("teams"), rs.getLong("public_teams"), rs.getLong("likes")));

        List<DailyCounts> daily = dailySeries(firstDay, today,
                perDay("app_user", since), perDay("team", since), perDay("team_like", since));

        List<PokemonUsage> topPokemon = jdbcTemplate.query(TOP_POKEMON_SQL, (rs, i) -> new PokemonUsage(
                rs.getInt("id"), rs.getString("name"), rs.getLong("teams")), TOP_POKEMON);

        List<MissedSearch> missed = jdbcTemplate.query(MISSED_SEARCHES, (rs, i) -> new MissedSearch(
                rs.getString("resource"), rs.getString("term"), rs.getLong("miss_count"),
                rs.getTimestamp("last_seen").toInstant()), since, TOP_MISSED_SEARCHES);

        return new UsageStatsDto(
                now,
                days,
                totals,
                count(ACTIVE_USERS, 24),
                count(ACTIVE_USERS, 7 * 24),
                count(TEAMS_EDITED, since),
                daily,
                topPokemon,
                missed);
    }

    private Map<LocalDate, Long> perDay(String table, Timestamp since) {
        Map<LocalDate, Long> counts = new HashMap<>();
        jdbcTemplate.query(PER_DAY.formatted(table), rs -> {
            counts.put(rs.getObject("day", LocalDate.class), rs.getLong("n"));
        }, since);
        return counts;
    }

    private long count(String sql, Object arg) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, arg);
        return value == null ? 0 : value;
    }

    /** One entry per day from {@code first} to {@code last}, with 0 for days without rows. */
    static List<DailyCounts> dailySeries(LocalDate first, LocalDate last, Map<LocalDate, Long> registrations,
                                         Map<LocalDate, Long> teams, Map<LocalDate, Long> likes) {
        List<DailyCounts> series = new ArrayList<>();
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            series.add(new DailyCounts(day,
                    registrations.getOrDefault(day, 0L),
                    teams.getOrDefault(day, 0L),
                    likes.getOrDefault(day, 0L)));
        }
        return series;
    }
}
