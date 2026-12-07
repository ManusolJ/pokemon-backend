package com.poketeambuilder.repositories;

import java.util.List;
import java.time.Instant;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import com.poketeambuilder.entities.SearchMiss;
import com.poketeambuilder.entities.compositeIDs.SearchMissId;

/**
 * Counters for catalog searches that found nothing. A repeat miss is a single UPDATE rather
 * than a load-and-save, so concurrent misses for the same term don't lose counts.
 */
public interface SearchMissRepository extends BaseRepository<SearchMiss, SearchMissId> {

    /**
     * Counts one more miss for an existing term. Returns the rows updated: {@code 0} when the
     * term has not been recorded yet.
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE SearchMiss sm
               SET sm.missCount = sm.missCount + 1, sm.lastSeen = :seenAt
             WHERE sm.id.resource = :resource AND sm.id.term = :term
            """)
    int incrementCount(@Param("resource") String resource, @Param("term") String term,
                       @Param("seenAt") Instant seenAt);

    /** Terms last searched at or after {@code since}, in the order and amount {@code pageable} asks. */
    List<SearchMiss> findByLastSeenGreaterThanEqual(Instant since, Pageable pageable);

    /** Bulk-deletes terms nobody has searched for since {@code cutoff}. Used by the daily cleanup. */
    @Modifying
    @Query("DELETE FROM SearchMiss sm WHERE sm.lastSeen < :cutoff")
    int deleteByLastSeenBefore(@Param("cutoff") Instant cutoff);
}
