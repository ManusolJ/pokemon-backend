package com.poketeambuilder.services.command;

import com.poketeambuilder.entities.SearchMiss;
import com.poketeambuilder.entities.compositeIDs.SearchMissId;

import com.poketeambuilder.repositories.SearchMissRepository;

import java.util.Locale;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.scheduling.annotation.Async;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Counts catalog searches that found nothing, per resource and normalised term. Nothing that
 * identifies who searched is stored.
 *
 * <p>{@link #record(String, String)} runs on a background thread in its own transaction: the
 * searches it observes run in read-only transactions, and a failure here must never fail or slow
 * the search. A failure is logged by Spring's async exception handler. Two first misses of the
 * same new term at the same instant can collide on the primary key; one of them is then lost,
 * which is acceptable for a counter like this.</p>
 */
@Service
@RequiredArgsConstructor
public class SearchMissCommandService {

    /** Longer input is not a name anyone types; it also bounds what a script can store. */
    static final int MAX_TERM_LENGTH = 50;
    static final int MIN_TERM_LENGTH = 2;

    /** New terms stop being stored past this many rows; known terms keep counting. */
    static final long MAX_ROWS = 10_000;

    static final int RETENTION_DAYS = 90;

    private final SearchMissRepository searchMissRepository;

    /** Records one search for {@code term} in {@code resource} that matched nothing. */
    @Async
    @Transactional
    public void record(String resource, String term) {
        String normalised = normalise(term);
        if (normalised == null) {
            return;
        }
        if (searchMissRepository.incrementCount(resource, normalised, Instant.now()) > 0) {
            return;
        }
        if (searchMissRepository.count() >= MAX_ROWS) {
            return;
        }
        searchMissRepository.save(SearchMiss.builder()
                .id(new SearchMissId(resource, normalised))
                .build());
    }

    /** Deletes terms nobody has searched for in {@link #RETENTION_DAYS} days. Returns how many. */
    @Transactional
    public int purgeStale() {
        return searchMissRepository.deleteByLastSeenBefore(Instant.now().minus(RETENTION_DAYS, ChronoUnit.DAYS));
    }

    /**
     * Lowercased, trimmed, with hyphens and runs of whitespace as one space (as the search itself
     * compares names), or {@code null} when the term is too short or too long to keep.
     */
    static String normalise(String term) {
        if (term == null) {
            return null;
        }
        String normalised = term.toLowerCase(Locale.ROOT)
                .replace('-', ' ')
                .replaceAll("\\s+", " ")
                .trim();
        if (normalised.length() < MIN_TERM_LENGTH || normalised.length() > MAX_TERM_LENGTH) {
            return null;
        }
        return normalised;
    }
}
