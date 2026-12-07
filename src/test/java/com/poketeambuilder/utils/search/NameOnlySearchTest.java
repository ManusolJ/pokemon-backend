package com.poketeambuilder.utils.search;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Only a search by name alone counts as a missed search: with other criteria set, an empty
 * result says nothing about the name.
 */
class NameOnlySearchTest {

    @SuppressWarnings("unused")
    private static final class Filter {
        private static final String CONSTANT = "ignored";
        private final String name;
        private final Integer typeId;
        private final List<Integer> ids;

        Filter(String name, Integer typeId, List<Integer> ids) {
            this.name = name;
            this.typeId = typeId;
            this.ids = ids;
        }
    }

    @Test
    @DisplayName("Returns the name when nothing else is set")
    void nameAlone() {
        assertThat(NameOnlySearch.termOf(new Filter("pikachuu", null, List.of()))).isEqualTo("pikachuu");
    }

    @Test
    @DisplayName("Ignores searches with other criteria")
    void nameWithOtherCriteria() {
        assertThat(NameOnlySearch.termOf(new Filter("pikachuu", 10, null))).isNull();
        assertThat(NameOnlySearch.termOf(new Filter("pikachuu", null, List.of(25)))).isNull();
    }

    @Test
    @DisplayName("Ignores filters without a name")
    void noName() {
        assertThat(NameOnlySearch.termOf(new Filter(" ", null, null))).isNull();
        assertThat(NameOnlySearch.termOf(null)).isNull();
    }
}
