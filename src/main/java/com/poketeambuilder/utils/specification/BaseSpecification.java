package com.poketeambuilder.utils.specification;

import com.poketeambuilder.utils.enums.SearchOperation;

import java.io.Serial;
import java.util.Collection;

import org.springframework.data.jpa.domain.Specification;

import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.CriteriaBuilder;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BaseSpecification<T> implements Specification<T> {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final char LIKE_ESCAPE = '\\';

    private final SearchCriteria criteria;

    @Override
    public Predicate toPredicate(@Nonnull Root<T> root, @Nullable CriteriaQuery<?> query, @Nonnull CriteriaBuilder cb) {

        Path<?> path = buildPath(root, criteria.key());

        Object value = criteria.value();

        SearchOperation operation = criteria.operation();

        return switch (operation) {
            case EQUAL -> value == null
                    ? cb.isNull(path)
                    : cb.equal(path, value);

            case LIKE -> {
                validateString(value, "LIKE");
                yield cb.like(searchableText(path, cb), containsPattern((String) value), LIKE_ESCAPE);
            }

            case IS_NULL -> cb.isNull(path);

            case GREATER_THAN_OR_EQUAL, LESS_THAN_OR_EQUAL -> buildComparablePredicate(operation, path, value, cb);

            case IN -> {
                if (!(value instanceof Collection<?> values)) {
                    throw new IllegalArgumentException("IN operation requires a Collection value");
                }
                yield values.isEmpty() ? cb.disjunction() : path.in(values);
            }
        };
    }

    private Path<?> buildPath(Root<T> root, String key) {
        if (!key.contains(".")) {
            return root.get(key);
        }

        String[] parts = key.split("\\.", 2);
        return joinFor(root, parts[0]).get(parts[1]);
    }

    /**
     * The join to read {@code attribute}'s fields through: a fetch already on the root, else a
     * join an earlier criterion made, else a new LEFT join. Without the reuse, every criterion on
     * an association joined its table again, so a team query filtering on two owner fields while
     * fetching the owner joined {@code app_user} three times.
     *
     * <p>A reused fetch may be an INNER join where the criterion would have made a LEFT one. That
     * makes no difference to equality, range and LIKE criteria, which no row without the
     * association passes anyway, nor to {@code IS NULL} on a mandatory association. Collection
     * fetches are never reused: filtering through one would trim the fetched collection. Reusing a
     * fetch as a join relies on Hibernate, whose fetches are also joins; elsewhere the check fails
     * and a new join is made.</p>
     */
    private From<?, ?> joinFor(Root<T> root, String attribute) {
        for (Fetch<T, ?> fetch : root.getFetches()) {
            if (fetch.getAttribute().getName().equals(attribute)
                    && !fetch.getAttribute().isCollection()
                    && fetch instanceof Join<?, ?> join) {
                return join;
            }
        }
        for (Join<T, ?> join : root.getJoins()) {
            if (join.getAttribute().getName().equals(attribute)) {
                return join;
            }
        }
        return root.join(attribute, JoinType.LEFT);
    }

    /**
     * The column as a LIKE compares it: lowercased, with hyphens read as spaces. PokéAPI names are
     * slugs ({@code swords-dance}), so this lets a search for {@code swords dance} find them.
     */
    private Expression<String> searchableText(Path<?> path, CriteriaBuilder cb) {
        return cb.function("replace", String.class,
                cb.lower(path.as(String.class)), cb.literal("-"), cb.literal(" "));
    }

    /**
     * Wraps a search term in wildcards, escaping any the caller supplied. Left unescaped,
     * {@code %} and {@code _} in user input act as pattern metacharacters — so a search for
     * {@code a_b} would also match {@code aab}, and a term of {@code %} would match the whole
     * table.
     */
    private String containsPattern(String value) {
        String escaped = value.trim().toLowerCase()
                .replace('-', ' ')
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        return "%" + escaped + "%";
    }

    private void validateString(Object value, String operation) {
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(operation + " operation requires a non-null String value");
        }
    }

    private void validateComparable(Object value, String operation) {
        if (value == null) {
            throw new IllegalArgumentException(operation + " operation requires a non-null value");
        }
        if (!(value instanceof Comparable<?>)) {
            throw new IllegalArgumentException(operation + " operation requires a Comparable value");
        }
    }

    @SuppressWarnings("unchecked")
    private <Y extends Comparable<? super Y>> Predicate buildComparablePredicate(
            SearchOperation op, Path<?> path, Object value, CriteriaBuilder cb) {

        validateComparable(value, op.name());

        Path<Y> typedPath = (Path<Y>) path;
        Y typedValue = (Y) value;

        return op == SearchOperation.GREATER_THAN_OR_EQUAL
                ? cb.greaterThanOrEqualTo(typedPath, typedValue)
                : cb.lessThanOrEqualTo(typedPath, typedValue);
    }
}
