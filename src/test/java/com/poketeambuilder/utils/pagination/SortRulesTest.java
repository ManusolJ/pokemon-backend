package com.poketeambuilder.utils.pagination;

import java.util.Set;
import java.util.List;

import com.poketeambuilder.entities.Team;
import com.poketeambuilder.entities.Pokemon;
import com.poketeambuilder.entities.PokemonMove;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.core.PropertyReferenceException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Guards the sort checks and the unique last sort key every paged query relies on. */
class SortRulesTest {

    @Test
    @DisplayName("Appends the tiebreaker after the requested keys")
    void appendsTiebreaker() {
        Pageable pageable = PageRequest.of(2, 20, Sort.by(Direction.DESC, "likeCount"));

        Pageable stable = SortRules.withTiebreakers(pageable, List.of(Sort.Order.asc("id")));

        assertThat(stable.getSort().toList())
                .containsExactly(Sort.Order.desc("likeCount"), Sort.Order.asc("id"));
        assertThat(stable.getPageNumber()).isEqualTo(2);
        assertThat(stable.getPageSize()).isEqualTo(20);
    }

    @Test
    @DisplayName("Keeps the client's direction when it already sorts by the tiebreaker")
    void doesNotDuplicateTiebreaker() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Direction.DESC, "id"));

        Pageable stable = SortRules.withTiebreakers(pageable, List.of(Sort.Order.asc("id")));

        assertThat(stable.getSort().toList()).containsExactly(Sort.Order.desc("id"));
    }

    @Test
    @DisplayName("An unsorted request is ordered by the tiebreaker alone")
    void unsortedGetsTiebreaker() {
        Pageable stable = SortRules.withTiebreakers(PageRequest.of(0, 10), List.of(Sort.Order.asc("id")));

        assertThat(stable.getSort().toList()).containsExactly(Sort.Order.asc("id"));
    }

    @Test
    @DisplayName("An unpaged request is left alone")
    void unpagedUntouched() {
        assertThat(SortRules.withTiebreakers(Pageable.unpaged(), List.of(Sort.Order.asc("id"))))
                .isSameAs(Pageable.unpaged());
    }

    @Test
    @DisplayName("Sorting by a property the entity doesn't have is refused")
    void rejectsUnknownProperty() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("nope"));

        assertThatThrownBy(() -> SortRules.requireKnownProperties(pageable, Pokemon.class))
                .isInstanceOf(PropertyReferenceException.class);
    }

    @Test
    @DisplayName("Known properties, including nested and composite-id paths, are accepted")
    void acceptsKnownProperties() {
        assertThatNoException().isThrownBy(() -> SortRules.requireKnownProperties(
                PageRequest.of(0, 20, Sort.by("name", "species.name")), Pokemon.class));
        assertThatNoException().isThrownBy(() -> SortRules.requireKnownProperties(
                PageRequest.of(0, 20, Sort.by("id.moveId", "id.learnMethod")), PokemonMove.class));
    }

    @Test
    @DisplayName("Team listings end on id descending, after the whitelisted keys")
    void whitelistAddsNewestFirstTiebreaker() {
        Pageable pageable = PageRequest.of(1, 12, Sort.by(Direction.DESC, "likeCount"));

        Pageable restricted = SortWhitelist.restrict(pageable, Set.of("likeCount", "createdAt"),
                Sort.by(Direction.DESC, "likeCount"));

        assertThat(restricted.getSort().toList())
                .containsExactly(Sort.Order.desc("likeCount"), Sort.Order.desc("id"));
    }

    @Test
    @DisplayName("Team listings fall back to the default sort, then id, when nothing is allowed")
    void whitelistFallbackKeepsTiebreaker() {
        Pageable pageable = PageRequest.of(0, 12, Sort.by("owner.email"));

        Pageable restricted = SortWhitelist.restrict(pageable, Set.of("likeCount"),
                Sort.by(Direction.DESC, "createdAt"));

        assertThat(restricted.getSort().toList())
                .containsExactly(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
        assertThatNoException().isThrownBy(() -> SortRules.requireKnownProperties(restricted, Team.class));
    }
}
