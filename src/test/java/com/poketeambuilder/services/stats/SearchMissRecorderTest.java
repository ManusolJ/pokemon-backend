package com.poketeambuilder.services.stats;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

class SearchMissRecorderTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final SearchMissRecorder recorder = new SearchMissRecorder(jdbc);

    @Test
    @DisplayName("Terms are stored as the search compares them: lowercased, hyphens as spaces")
    void normalisesLikeTheSearch() {
        assertThat(SearchMissRecorder.normalise("  Mr.-Mime   Jr ")).isEqualTo("mr. mime jr");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "a", "123456789012345678901234567890123456789012345678901"})
    @DisplayName("Too short or too long terms are not stored")
    void dropsUnusableTerms(String term) {
        recorder.record("Pokemon", term);

        verifyNoInteractions(jdbc);
    }

    @Test
    @DisplayName("A known term is counted again without inserting")
    void bumpsKnownTerm() {
        when(jdbc.update(contains("UPDATE search_miss"), anyString(), anyString())).thenReturn(1);

        recorder.record("Pokemon", "Pikachuu");

        verify(jdbc).update(contains("UPDATE search_miss"), eq("Pokemon"), eq("pikachuu"));
        verify(jdbc, never()).update(contains("INSERT"), anyString(), anyString(), anyInt());
    }

    @Test
    @DisplayName("A new term is inserted, capped by the row limit")
    void insertsNewTermUnderTheCap() {
        recorder.record("Move", "flamethrowr");

        verify(jdbc).update(contains("INSERT INTO search_miss"), eq("Move"), eq("flamethrowr"),
                eq(SearchMissRecorder.MAX_ROWS));
    }

    @Test
    @DisplayName("A database failure is logged, never thrown into the search")
    void swallowsDatabaseFailures() {
        when(jdbc.update(anyString(), anyString(), anyString()))
                .thenThrow(new DataAccessResourceFailureException("down"));

        assertThatNoException().isThrownBy(() -> recorder.record("Pokemon", "pikachuu"));
    }
}
