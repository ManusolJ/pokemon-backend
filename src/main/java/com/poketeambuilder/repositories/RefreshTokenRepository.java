package com.poketeambuilder.repositories;

import java.util.UUID;
import java.util.Optional;
import java.time.Instant;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import com.poketeambuilder.entities.RefreshToken;

import com.poketeambuilder.utils.enums.UserRole;

/**
 * Storage for issued refresh tokens. Tokens are persisted as SHA-256 hashes and
 * grouped into rotation lineages via {@link RefreshToken#getFamilyId()} so detected reuse
 * can revoke an entire family at once.
 */
public interface RefreshTokenRepository extends BaseRepository<RefreshToken, Long> {

    /** Looks up a stored token by its SHA-256 hash. */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Spends a token by flipping {@code revoked} only if it is still unset.
     *
     * <p>Deliberately leaves the persistence context alone: the caller still holds the loaded
     * token and its owner, and clearing would detach them mid-request.</p>
     */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.id = :id AND rt.revoked = false")
    int revokeIfActive(@Param("id") Long id);

    /**
     * Bulk-revokes every token in the given rotation family in a single UPDATE. Avoids the
     * load-and-iterate pattern when token-reuse is detected and we need to invalidate the
     * whole lineage immediately.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.familyId = :familyId")
    int revokeByFamilyId(@Param("familyId") UUID familyId);

    /**
     * Bulk-revokes every token issued to the given user in a single UPDATE. Used on password
     * change, account disable, and password reset. Invalidates every active session.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.user.id = :userId")
    int revokeByUserId(@Param("userId") Long userId);

    /**
     * Bulk-deletes tokens whose expiry has passed. Intended for the scheduled cleanup job.
     */
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < :cutoff")
    void deleteByExpiresAtBefore(@Param("cutoff") Instant cutoff);

    /**
     * Distinct users issued a token since {@code since}: a sign-in or a refresh, so users active
     * in that span. Accounts with {@code excludedRole} aren't counted, so admins checking the
     * site don't show up as activity. Expired tokens are purged daily, so this can't look back
     * past their lifetime.
     */
    @Query("""
            SELECT COUNT(DISTINCT rt.user.id) FROM RefreshToken rt
            WHERE rt.createdAt >= :since AND rt.user.role <> :excludedRole
            """)
    long countUsersIssuedTokensSince(@Param("since") Instant since, @Param("excludedRole") UserRole excludedRole);
}
