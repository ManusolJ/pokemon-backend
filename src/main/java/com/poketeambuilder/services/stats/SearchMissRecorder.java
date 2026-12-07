package com.poketeambuilder.services.stats;

import java.util.Locale;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.scheduling.annotation.Async;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Counts catalog searches that found nothing, per resource and normalised term, in
 * {@code search_miss}. Nothing identifies who searched.
 *
 * <p>Recording runs on a background thread: the searches it observes run in read-only
 * transactions, and a failure here must never fail or slow the search itself.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchMissRecorder {

    /** Longer input is not a name anyone types; it also bounds what a script can store. */
    static final int MAX_TERM_LENGTH = 50;
    static final int MIN_TERM_LENGTH = 2;

    /** New terms stop being stored past this many rows; known terms keep counting. */
    static final int MAX_ROWS = 10_000;

    static final int RETENTION_DAYS = 90;

    private static final String BUMP = """
            UPDATE search_miss SET miss_count = miss_count + 1, last_seen = NOW()
            WHERE resource = ? AND term = ?""";

    private static final String INSERT = """
            INSERT INTO search_miss (resource, term)
            SELECT ?, ? WHERE (SELECT count(*) FROM search_miss) < ?
            ON CONFLICT (resource, term)
            DO UPDATE SET miss_count = search_miss.miss_count + 1, last_seen = NOW()""";

    private static final String PURGE = """
            DELETE FROM search_miss WHERE last_seen < NOW() - make_interval(days => ?)""";

    private final JdbcTemplate jdbcTemplate;

    /** Records one search for {@code term} in {@code resource} that matched nothing. */
    @Async
    public void record(String resource, String term) {
        String normalised = normalise(term);
        if (normalised == null) {
            return;
        }
        try {
            if (jdbcTemplate.update(BUMP, resource, normalised) == 0) {
                jdbcTemplate.update(INSERT, resource, normalised, MAX_ROWS);
            }
        } catch (RuntimeException e) {
            log.warn("Could not record a missed {} search", resource, e);
        }
    }

    /** Deletes terms nobody has searched for in {@link #RETENTION_DAYS} days. */
    public int purgeStale() {
        return jdbcTemplate.update(PURGE, RETENTION_DAYS);
    }

    /**
     * Lowercased, trimmed, inner whitespace and hyphens collapsed to one space (as the search
     * itself compares them), or {@code null} when the term is too short or too long to keep.
     */
    static String normalise(String term) {
        if (term == null) {
            return null;
        }
        String normalised = term.toLowerCase(Locale.ROOT)
                .replace('-', ' ')
                .replaceAll("\s+", " ")
                .trim();
        if (normalised.length() < MIN_TERM_LENGTH || normalised.length() > MAX_TERM_LENGTH) {
            return null;
        }
        return normalised;
    }
}
