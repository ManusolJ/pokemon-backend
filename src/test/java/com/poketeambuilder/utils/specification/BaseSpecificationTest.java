package com.poketeambuilder.utils.specification;

import com.poketeambuilder.utils.enums.SearchOperation;

import java.util.Set;
import java.util.List;
import java.util.Collection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.CriteriaBuilder;

/**
 * Covers the translation from {@link SearchCriteria} to a Criteria API predicate.
 */
class BaseSpecificationTest {

    private final Root<Object> root = mockRoot();
    private final CriteriaBuilder cb = mock(CriteriaBuilder.class);

    @Test
    @DisplayName("LIKE escapes wildcards the caller supplied")
    void likeEscapesUserSuppliedWildcards() {
        Path<String> path = stringPath();
        Expression<String> searchable = searchable(path);

        toPredicate(new SearchCriteria("name", "a_b%c", SearchOperation.LIKE));

        verify(cb).like(eq(searchable), eq("%a\\_b\\%c%"), eq('\\'));
    }

    @Test
    @DisplayName("LIKE trims and lowercases before wrapping in wildcards")
    void likeNormalisesTheTerm() {
        Path<String> path = stringPath();
        Expression<String> searchable = searchable(path);

        toPredicate(new SearchCriteria("name", "  Pikachu  ", SearchOperation.LIKE));

        verify(cb).like(eq(searchable), eq("%pikachu%"), eq('\\'));
    }

    @Test
    @DisplayName("LIKE treats hyphens and spaces alike, so 'swords dance' finds 'swords-dance'")
    void likeTreatsHyphensAsSpaces() {
        Path<String> path = stringPath();
        Expression<String> searchable = searchable(path);

        toPredicate(new SearchCriteria("name", "Swords-Dance", SearchOperation.LIKE));
        toPredicate(new SearchCriteria("name", "swords dance", SearchOperation.LIKE));

        verify(cb, times(2)).like(eq(searchable), eq("%swords dance%"), eq('\\'));
    }

    @Test
    @DisplayName("EQUAL with a null value becomes IS NULL rather than = null")
    void equalWithNullBecomesIsNull() {
        Path<Object> path = objectPath();

        toPredicate(new SearchCriteria("nature", null, SearchOperation.EQUAL));

        verify(cb).isNull(path);
    }

    @Test
    @DisplayName("A dotted key joins the association instead of reading a nested field")
    void dottedKeyProducesLeftJoin() {
        Join<Object, Object> join = mock(Join.class);
        Path<Object> joined = objectPathOn(join, "id");
        when(root.join("owner", JoinType.LEFT)).thenReturn(join);

        toPredicate(new SearchCriteria("owner.id", 7L, SearchOperation.EQUAL));

        verify(root).join("owner", JoinType.LEFT);
        verify(cb).equal(joined, 7L);
    }

    @Test
    @DisplayName("A dotted key reuses a fetch already on the root instead of joining the table again")
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void dottedKeyReusesAnExistingFetch() {
        Join<Object, Object> fetched = mock(Join.class, withSettings().extraInterfaces(Fetch.class));
        Attribute owner = attribute("owner", false);
        when(fetched.getAttribute()).thenReturn(owner);
        when(((Fetch) fetched).getAttribute()).thenReturn(owner);
        when(root.getFetches()).thenReturn((Set) Set.of(fetched));
        Path<Object> joined = objectPathOn(fetched, "id");

        toPredicate(new SearchCriteria("owner.id", 7L, SearchOperation.EQUAL));

        verify(root, never()).join(any(String.class), any(JoinType.class));
        verify(cb).equal(joined, 7L);
    }

    @Test
    @DisplayName("Two criteria on the same association share one join")
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void criteriaShareAJoin() {
        Join<Object, Object> existing = mock(Join.class);
        Attribute owner = attribute("owner", false);
        when(existing.getAttribute()).thenReturn(owner);
        when(root.getJoins()).thenReturn((Set) Set.of(existing));
        Path<Object> joined = objectPathOn(existing, "deletedAt");

        toPredicate(new SearchCriteria("owner.deletedAt", null, SearchOperation.IS_NULL));

        verify(root, never()).join(any(String.class), any(JoinType.class));
        verify(cb).isNull(joined);
    }

    @Test
    @DisplayName("A collection fetch is not filtered through, since that would trim the fetched collection")
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void collectionFetchesAreNotReused() {
        Join<Object, Object> fetched = mock(Join.class, withSettings().extraInterfaces(Fetch.class));
        Attribute pokemon = attribute("pokemon", true);
        when(((Fetch) fetched).getAttribute()).thenReturn(pokemon);
        when(root.getFetches()).thenReturn((Set) Set.of(fetched));
        Join<Object, Object> own = mock(Join.class);
        objectPathOn(own, "id");
        when(root.join("pokemon", JoinType.LEFT)).thenReturn(own);

        toPredicate(new SearchCriteria("pokemon.id", 25, SearchOperation.EQUAL));

        verify(root).join("pokemon", JoinType.LEFT);
    }

    @Test
    @DisplayName("LIKE against a non-string value is rejected")
    void likeRejectsNonStringValues() {
        stringPath();

        assertThatThrownBy(() -> toPredicate(new SearchCriteria("name", 42, SearchOperation.LIKE)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LIKE");
    }

    @Test
    @DisplayName("A range bound with a null value is rejected rather than silently dropped")
    void comparableRejectsNullValues() {
        objectPath();

        assertThatThrownBy(() -> toPredicate(new SearchCriteria("baseSpeed", null, SearchOperation.GREATER_THAN_OR_EQUAL)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("GREATER_THAN_OR_EQUAL");
    }

    @Test
    @DisplayName("Range bounds map to inclusive comparisons")
    void rangeBoundsAreInclusive() {
        Path<Object> path = objectPath();

        toPredicate(new SearchCriteria("baseSpeed", 80, SearchOperation.GREATER_THAN_OR_EQUAL));
        verify(cb).greaterThanOrEqualTo(any(), eq(80));

        toPredicate(new SearchCriteria("baseSpeed", 120, SearchOperation.LESS_THAN_OR_EQUAL));
        verify(cb).lessThanOrEqualTo(any(), eq(120));

        assertThat(path).isNotNull();
    }

    @Test
    @DisplayName("IN maps a list of values to path IN (...)")
    void inMapsToPathIn() {
        Path<Object> path = objectPath();
        List<Integer> ids = List.of(3, 1, 2);

        toPredicate(new SearchCriteria("id", ids, SearchOperation.IN));

        verify(path).in(ids);
    }

    @Test
    @DisplayName("IN with an empty list matches nothing instead of everything")
    void inWithEmptyListMatchesNothing() {
        Path<Object> path = objectPath();
        Predicate none = mock(Predicate.class);
        when(cb.disjunction()).thenReturn(none);

        assertThat(toPredicate(new SearchCriteria("id", List.of(), SearchOperation.IN))).isSameAs(none);
        verify(path, never()).in(any(Collection.class));
    }

    @Test
    @DisplayName("IN against a non-collection value is rejected")
    void inRejectsNonCollectionValues() {
        objectPath();

        assertThatThrownBy(() -> toPredicate(new SearchCriteria("id", 7, SearchOperation.IN)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("IN");
    }

    @SuppressWarnings("rawtypes")
    private Attribute attribute(String name, boolean collection) {
        Attribute attribute = mock(Attribute.class);
        when(attribute.getName()).thenReturn(name);
        when(attribute.isCollection()).thenReturn(collection);
        return attribute;
    }

    private Predicate toPredicate(SearchCriteria criteria) {
        return new BaseSpecification<>(criteria).toPredicate(root, null, cb);
    }

    @SuppressWarnings("unchecked")
    private Root<Object> mockRoot() {
        return mock(Root.class);
    }

    @SuppressWarnings("unchecked")
    private Path<Object> objectPath() {
        Path<Object> path = mock(Path.class);
        when(root.get(any(String.class))).thenReturn(path);
        return path;
    }

    @SuppressWarnings("unchecked")
    private Path<Object> objectPathOn(Join<Object, Object> join, String attribute) {
        Path<Object> path = mock(Path.class);
        when(join.get(attribute)).thenReturn(path);
        return path;
    }

    @SuppressWarnings("unchecked")
    private Path<String> stringPath() {
        Path<String> path = mock(Path.class);
        Path<Object> raw = mock(Path.class);
        when(root.get(any(String.class))).thenReturn(raw);
        when(raw.as(String.class)).thenReturn(path);
        return path;
    }

    /** Stubs lower(path) and the replace('-', ' ') wrapped around it; returns the outer expression. */
    @SuppressWarnings("unchecked")
    private Expression<String> searchable(Path<String> path) {
        Expression<String> lowered = mock(Expression.class);
        Expression<String> replaced = mock(Expression.class);
        when(cb.lower(path)).thenReturn(lowered);
        when(cb.function(eq("replace"), eq(String.class), eq(lowered), any(), any())).thenReturn(replaced);
        return replaced;
    }
}
