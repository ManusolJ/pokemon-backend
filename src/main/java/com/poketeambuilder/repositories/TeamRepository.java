package com.poketeambuilder.repositories;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

import com.poketeambuilder.entities.Team;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * CRUD + specification queries for {@link Team}. The denormalised {@link Team#getLikeCount()}
 * is maintained by a database trigger on {@code team_like} (V26), so nothing here writes it.
 */
public interface TeamRepository extends BaseRepository<Team, Long> {

    /** Whether the team exists and its owner hasn't been tombstoned. Gates the public single-team read. */
    boolean existsByIdAndOwnerDeletedAtIsNull(Long id);

    /**
     * Resolves a share link to its team, public or private, unless the owner has been tombstoned.
     * Backs the anonymous read-only share view.
     */
    @Query("SELECT t.id FROM Team t WHERE t.slug = :slug AND t.owner.deletedAt IS NULL")
    Optional<Long> findShareableIdBySlug(@Param("slug") String slug);

    /**
     * Loads a team and holds its row lock until the transaction ends. Edits of one team run one
     * at a time, so the version a request checks is still the version it writes over.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Team t WHERE t.id = :id")
    Optional<Team> findByIdForUpdate(@Param("id") Long id);

    /** Teams visible in the public listing. Usage stats total. */
    long countByIsPublicTrue();

    /** Whether any team is built for the format. */
    boolean existsByFormatId(Integer formatId);

    /** Creation instants since {@code since}. Bucketed per day by the usage stats. */
    @Query("SELECT t.createdAt FROM Team t WHERE t.createdAt >= :since")
    List<Instant> findCreatedAtSince(@Param("since") Instant since);

    /**
     * Teams saved again after creation whose last save is at or after {@code since}. Every
     * update bumps {@code version} (likes don't: the like counter is written by a trigger), so
     * {@code version > 0} means the team was edited at least once.
     */
    @Query("SELECT COUNT(t) FROM Team t WHERE t.updatedAt >= :since AND t.version > 0")
    long countEditedSince(@Param("since") Instant since);
}
