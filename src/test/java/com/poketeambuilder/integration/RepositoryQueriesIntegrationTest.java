package com.poketeambuilder.integration;

import java.util.List;
import java.time.Instant;

import com.poketeambuilder.entities.Team;
import com.poketeambuilder.entities.AppUser;
import com.poketeambuilder.entities.SeedLog;

import com.poketeambuilder.repositories.MoveRepository;
import com.poketeambuilder.repositories.SeedLogRepository;
import com.poketeambuilder.repositories.PokemonRepository;
import com.poketeambuilder.repositories.SpeciesRepository;
import com.poketeambuilder.repositories.TeamRepository;
import com.poketeambuilder.repositories.UserRepository;
import com.poketeambuilder.repositories.PokemonMoveRepository;
import com.poketeambuilder.repositories.PokemonAbilityRepository;

import com.poketeambuilder.utils.enums.SeedStatus;
import com.poketeambuilder.utils.enums.UserRole;
import com.poketeambuilder.utils.enums.SearchOperation;
import com.poketeambuilder.utils.specification.SpecificationBuilder;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import org.hibernate.Hibernate;

import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Covers the derived and hand-written queries.
 *
 */
class RepositoryQueriesIntegrationTest extends PostgresTestBase {

    @Autowired private EntityManager em;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private SeedLogRepository seedLogRepository;
    @Autowired private MoveRepository moveRepository;
    @Autowired private PokemonRepository pokemonRepository;
    @Autowired private SpeciesRepository speciesRepository;
    @Autowired private PokemonMoveRepository pokemonMoveRepository;
    @Autowired private PokemonAbilityRepository pokemonAbilityRepository;

    // --- last-administrator lock -------------------------------------------------------------

    @Test
    @DisplayName("Locks only administrators who could actually sign in")
    void locksSignedInCapableAdminsOnly() {
        persist(admin("oak", true, null));
        persist(admin("elm", false, null));
        persist(admin("birch", true, Instant.now()));
        persist(regular("ash"));
        em.flush();

        assertThat(userRepository.lockActiveByRole(UserRole.ADMIN)).extracting(AppUser::getUsername).containsExactly("oak");
        assertThat(userRepository.lockActiveByRole(UserRole.USER)).extracting(AppUser::getUsername).containsExactly("ash");
    }

    // --- identifier lookups ----------------------------------------------------------------------

    @Test
    @DisplayName("Username and e-mail lookups ignore case and skip tombstoned rows")
    void identifierLookupsIgnoreCase() {
        persist(regular("Ash"));
        AppUser gone = regular("gary");
        gone.setDeletedAt(Instant.now());
        persist(gone);
        em.flush();

        assertThat(userRepository.findByUsernameIgnoreCaseAndDeletedAtIsNull("ASH")).isPresent();
        assertThat(userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull("Ash@Test.Local")).isPresent();
        assertThat(userRepository.existsByUsernameIgnoreCaseAndDeletedAtIsNull("ash")).isTrue();
        assertThat(userRepository.existsByUsernameIgnoreCaseAndDeletedAtIsNull("GARY")).isFalse();
    }

    @Test
    @DisplayName("The id lookup used for every authenticated request skips tombstoned rows")
    void idLookupSkipsTombstonedRows() {
        AppUser live = regular("ash");
        AppUser gone = regular("gary");
        gone.setDeletedAt(Instant.now());
        persist(live);
        persist(gone);
        em.flush();

        assertThat(userRepository.findByIdAndDeletedAtIsNull(live.getId())).isPresent();
        assertThat(userRepository.findByIdAndDeletedAtIsNull(gone.getId())).isEmpty();
    }

    // --- public team visibility -------------------------------------------------------------

    @Test
    @DisplayName("A team whose owner is tombstoned stops counting as visible")
    void teamsOfTombstonedOwnersAreNotVisible() {
        long live = givenATeamOwnedBy("ash", null);
        long orphaned = givenATeamOwnedBy("gary", Instant.now());
        em.flush();

        assertThat(teamRepository.existsByIdAndOwnerDeletedAtIsNull(live)).isTrue();
        assertThat(teamRepository.existsByIdAndOwnerDeletedAtIsNull(orphaned)).isFalse();
    }

    @Test
    @DisplayName("Filtering on owner fields while fetching the owner runs, pages and counts correctly")
    void ownerCriteriaJoinThroughTheFetch() {
        long live = givenATeamOwnedBy("ash", null);
        givenATeamOwnedBy("gary", Instant.now());
        em.flush();
        em.clear();

        Specification<Team> fetchOwner = (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class) {
                root.fetch("owner");
            }
            return cb.conjunction();
        };
        Specification<Team> criteria = new SpecificationBuilder<Team>()
                .with("owner.deletedAt", null, SearchOperation.IS_NULL)
                .with("owner.username", "ash", SearchOperation.EQUAL)
                .build();

        Page<Team> page = teamRepository.findAll(fetchOwner.and(criteria), PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Team::getId).containsExactly(live);
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(Hibernate.isInitialized(page.getContent().getFirst().getOwner())).isTrue();
    }

    // --- share links -------------------------------------------------------------------------------

    @Test
    @DisplayName("A share link resolves to its team whether or not the team is public")
    void shareLinksResolvePrivateTeams() {
        long team = givenATeamOwnedBy("ash", null);
        native_("UPDATE team SET share_slug = 'slug-ash', is_public = false WHERE id = " + team);
        em.flush();

        assertThat(teamRepository.findShareableIdBySlug("slug-ash")).contains(team);
        assertThat(teamRepository.findShareableIdBySlug("slug-unknown")).isEmpty();
    }

    @Test
    @DisplayName("A share link stops resolving once the owner's account is tombstoned")
    void shareLinksDieWithTheAccount() {
        long team = givenATeamOwnedBy("gary", Instant.now());
        native_("UPDATE team SET share_slug = 'slug-gary' WHERE id = " + team);
        em.flush();

        assertThat(teamRepository.findShareableIdBySlug("slug-gary")).isEmpty();
    }

    // --- roster legality ----------------------------------------------------------------------

    @Test
    @DisplayName("Ability legality resolves through the composite id")
    void abilityLegalityResolvesThroughTheCompositeId() {
        givenPikachuWithStaticAndThunderbolt();

        assertThat(pokemonAbilityRepository.existsByIdPokemonIdAndIdAbilityId(25, 9)).isTrue();
        assertThat(pokemonAbilityRepository.existsByIdPokemonIdAndIdAbilityId(25, 999)).isFalse();
    }

    @Test
    @DisplayName("Learnable moves come back de-duplicated across learn methods")
    void learnableMovesAreDistinct() {
        givenPikachuWithStaticAndThunderbolt();

        List<Integer> learnable = pokemonMoveRepository.findLearnableMoveIds(25, List.of(85, 999));

        assertThat(learnable).containsExactly(85);
    }

    @Test
    @DisplayName("A form that learns nothing requested returns empty rather than null")
    void unknownMovesReturnEmpty() {
        givenPikachuWithStaticAndThunderbolt();

        assertThat(pokemonMoveRepository.findLearnableMoveIds(25, List.of(999))).isEmpty();
    }

    // --- page lookups by slug --------------------------------------------------------------------

    @Test
    @DisplayName("A species slug resolves to its default form; other forms and unknown slugs don't")
    void speciesSlugResolvesToTheDefaultForm() {
        givenPikachuWithStaticAndThunderbolt();
        native_("""
                INSERT INTO pokemon (id, name, primary_type_id, species_id, is_default_form,
                                     base_hp, base_atk, base_def, base_sp_atk, base_sp_def, base_speed)
                VALUES (10080, 'pikachu-rock-star', 13, 25, false, 35, 55, 40, 50, 50, 90)
                """);

        assertThat(pokemonRepository.findDefaultFormIdBySpeciesName("pikachu")).contains(25);
        assertThat(pokemonRepository.findDefaultFormIdBySpeciesName("raichu")).isEmpty();
    }

    @Test
    @DisplayName("A move slug resolves to its id, and the catalog index lists species and moves by id")
    void moveSlugAndCatalogIndex() {
        givenPikachuWithStaticAndThunderbolt();

        assertThat(moveRepository.findIdByName("thunderbolt")).contains(85);
        assertThat(moveRepository.findIdByName("thunder-bolt")).isEmpty();
        assertThat(speciesRepository.findCatalogEntries())
                .singleElement()
                .satisfies(entry -> {
                    assertThat(entry.getId()).isEqualTo(25);
                    assertThat(entry.getName()).isEqualTo("pikachu");
                });
        assertThat(moveRepository.findCatalogEntries()).extracting(entry -> entry.getName()).containsExactly("thunderbolt");
    }

    // --- startup reconciliation ------------------------------------------------------------------

    @Test
    @DisplayName("Interrupted runs are closed off and stamped, finished ones left alone")
    void failRunningLogsClosesOnlyTheRunningOne() {
        SeedLog completed = seedLogRepository.save(SeedLog.builder().status(SeedStatus.COMPLETED).build());
        SeedLog running = seedLogRepository.save(SeedLog.builder().status(SeedStatus.RUNNING).build());
        em.flush();

        int reconciled = seedLogRepository.failRunningLogs(SeedStatus.FAILED, SeedStatus.RUNNING);
        em.clear();

        assertThat(reconciled).isEqualTo(1);
        assertThat(seedLogRepository.findById(running.getId()))
                .get()
                .satisfies(log -> {
                    assertThat(log.getStatus()).isEqualTo(SeedStatus.FAILED);
                    assertThat(log.getCompletedAt()).isNotNull();
                });
        assertThat(seedLogRepository.findById(completed.getId()))
                .get()
                .extracting(SeedLog::getStatus)
                .isEqualTo(SeedStatus.COMPLETED);
    }

    @Test
    @DisplayName("With nothing running, reconciliation is a no-op")
    void reconciliationIsANoOpWhenNothingIsRunning() {
        seedLogRepository.save(SeedLog.builder().status(SeedStatus.COMPLETED).build());
        em.flush();

        assertThat(seedLogRepository.failRunningLogs(SeedStatus.FAILED, SeedStatus.RUNNING)).isZero();
    }

    // --- fixtures ---------------------------------------------------------------------------------

    private AppUser admin(String username, boolean enabled, Instant deletedAt) {
        AppUser user = AppUser.builder()
                .username(username)
                .email(username + "@test.local")
                .password("hash")
                .role(UserRole.ADMIN)
                .enabled(enabled)
                .build();
        user.setDeletedAt(deletedAt);
        return user;
    }

    private AppUser regular(String username) {
        return AppUser.builder()
                .username(username)
                .email(username + "@test.local")
                .password("hash")
                .role(UserRole.USER)
                .enabled(true)
                .build();
    }

    private void persist(AppUser user) {
        em.persist(user);
    }

    private long givenATeamOwnedBy(String username, Instant deletedAt) {
        AppUser owner = regular(username);
        owner.setDeletedAt(deletedAt);
        em.persist(owner);
        em.flush();

        em.createNativeQuery("INSERT INTO team (user_id, name) VALUES (:owner, :name)")
                .setParameter("owner", owner.getId())
                .setParameter("name", username + "'s team")
                .executeUpdate();

        return ((Number) em.createNativeQuery(
                        "SELECT id FROM team WHERE user_id = :owner")
                .setParameter("owner", owner.getId())
                .getSingleResult()).longValue();
    }

    private void givenPikachuWithStaticAndThunderbolt() {
        native_("INSERT INTO type (id, name) VALUES (13, 'electric')");
        native_("INSERT INTO ability (id, name) VALUES (9, 'static')");
        native_("INSERT INTO move (id, name, type_id, category) VALUES (85, 'thunderbolt', 13, 'special')");
        native_("INSERT INTO pokemon_species (id, name, genus, national_dex_number, generation) VALUES (25, 'pikachu', 'Mouse', 25, 1)");
        native_("""
                INSERT INTO pokemon (id, name, primary_type_id, species_id,
                                     base_hp, base_atk, base_def, base_sp_atk, base_sp_def, base_speed)
                VALUES (25, 'pikachu', 13, 25, 35, 55, 40, 50, 50, 90)
                """);
        native_("INSERT INTO pokemon_ability (pokemon_id, ability_id, slot, is_hidden) VALUES (25, 9, 1, false)");
        native_("INSERT INTO pokemon_move (pokemon_id, move_id, learn_method, level_learned_at) VALUES (25, 85, 'level-up', 26)");
        native_("INSERT INTO pokemon_move (pokemon_id, move_id, learn_method, level_learned_at) VALUES (25, 85, 'machine', null)");
        em.flush();
    }

    private void native_(String sql) {
        em.createNativeQuery(sql).executeUpdate();
    }
}
