package com.poketeambuilder.utils.pagination;

import java.util.List;
import java.util.ArrayList;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.core.PropertyPath;
import org.springframework.data.core.PropertyReferenceException;

/**
 * Rules every paged query follows: the client may only sort by properties the entity has, and
 * the final order is always unique.
 */
public final class SortRules {

    private SortRules() {

    }

    /**
     * Fails with {@link PropertyReferenceException} (mapped to 400) when the sort names a property
     * {@code entityType} does not have.
     */
    public static void requireKnownProperties(Pageable pageable, Class<?> entityType) {
        for (Sort.Order order : pageable.getSort()) {
            PropertyPath.from(order.getProperty(), entityType);
        }
    }

    /**
     * Appends each tiebreaker whose property the sort doesn't already use.
     */
    public static Pageable withTiebreakers(Pageable pageable, List<Sort.Order> tiebreakers) {
        if (pageable.isUnpaged()) {
            return pageable;
        }

        List<Sort.Order> orders = new ArrayList<>(pageable.getSort().toList());

        for (Sort.Order tiebreaker : tiebreakers) {
            boolean alreadySorted = orders.stream()
                    .anyMatch(order -> order.getProperty().equals(tiebreaker.getProperty()));

            if (!alreadySorted) {
                orders.add(tiebreaker);
            }
        }

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }
}
