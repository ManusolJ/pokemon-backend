package com.poketeambuilder.integration;

import java.util.List;
import java.util.UUID;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.poketeambuilder.entities.AppUser;
import com.poketeambuilder.entities.SearchMiss;
import com.poketeambuilder.entities.RefreshToken;
import com.poketeambuilder.entities.compositeIDs.SearchMissId;

import com.poketeambuilder.repositories.UserRepository;
import com.poketeambuilder.repositories.TeamRepository;
import com.poketeambuilder.repositories.SearchMissRepository;
import com.poketeambuilder.repositories.TeamPokemonRepository;
import com.poketeambuilder.repositories.RefreshTokenRepository;

import com.poketeambuilder.utils.enums.UserRole;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;

import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the usage-stats and missed-search repository queries against the real schema.
 */
class UsageStatsQueriesIntegrationTest extends PostgresTestBase {

    @Autowired private EntityManager em;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private SearchMissRepository searchMissRepository;
    @Autowired private TeamPokemonRepository teamPokemonRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;

    @Test
    @DisplayName("Counts live accounts, registrations since a cutoff, and non-admin users with recent sessions")
    void countsUsersAndActivity() {
        Instant hourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        AppUser ash = persist(user("ash"));
        persist(user("misty"));
        AppUser gary = user("gary");
        gary.setDeletedAt(Instant.now());
        persist(gary);
        AppUser oak = user("oak");
        oak.setRole(UserRole.ADMIN);
        persist(oak);
        session(ash);
        session(ash);
        session(oak);
        em.flush();

        assertThat(userRepository.countByDeletedAtIsNull()).isEqualTo(3);
        assertThat(userRepository.findCreatedAtSince(hourAgo)).hasSize(4);
        assertThat(refreshTokenRepository.countUsersIssuedTokensSince(hourAgo, UserRole.ADMIN)).isEqualTo(1);
        assertThat(refreshTokenRepository.countUsersIssuedTokensSince(Instant.now().plusSeconds(60), UserRole.ADMIN)).isZero();
    }

    @Test
    @DisplayName("Team counts and the most-used list run on an empty roster table")
    void teamQueriesRun() {
        assertThat(teamRepository.countByIsPublicTrue()).isZero();
        assertThat(teamRepository.countEditedSince(Instant.EPOCH)).isZero();
        assertThat(teamRepository.findCreatedAtSince(Instant.EPOCH)).isEmpty();
        assertThat(teamPokemonRepository.findMostUsedPokemon(PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    @DisplayName("A missed term is inserted once, then counted up, listed and purged")
    void missedSearchLifecycle() {
        searchMissRepository.save(SearchMiss.builder().id(new SearchMissId("Pokemon", "pikachuu")).build());
        em.flush();

        assertThat(searchMissRepository.incrementCount("Pokemon", "pikachuu", Instant.now())).isEqualTo(1);
        assertThat(searchMissRepository.incrementCount("Pokemon", "unknown", Instant.now())).isZero();
        em.clear();

        List<SearchMiss> listed = searchMissRepository.findByLastSeenGreaterThanEqual(
                Instant.now().minus(1, ChronoUnit.DAYS), PageRequest.of(0, 20, Sort.by(Sort.Order.desc("missCount"))));
        assertThat(listed).singleElement().satisfies(miss -> assertThat(miss.getMissCount()).isEqualTo(2));

        assertThat(searchMissRepository.deleteByLastSeenBefore(Instant.now().minus(90, ChronoUnit.DAYS))).isZero();
        assertThat(searchMissRepository.deleteByLastSeenBefore(Instant.now().plusSeconds(60))).isEqualTo(1);
    }

    private AppUser user(String username) {
        return AppUser.builder()
                .username(username)
                .email(username + "@test.local")
                .password("hash")
                .role(UserRole.USER)
                .enabled(true)
                .build();
    }

    private AppUser persist(AppUser user) {
        em.persist(user);
        return user;
    }

    private void session(AppUser user) {
        em.persist(RefreshToken.builder()
                .tokenHash(UUID.randomUUID().toString().replace("-", ""))
                .user(user)
                .familyId(UUID.randomUUID())
                .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
                .build());
    }
}
