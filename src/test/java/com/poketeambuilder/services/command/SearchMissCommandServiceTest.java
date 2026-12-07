package com.poketeambuilder.services.command;

import com.poketeambuilder.entities.SearchMiss;

import com.poketeambuilder.repositories.SearchMissRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Missed searches are counted per normalised term, and a script typing random terms can't grow
 * the table without bound.
 */
@ExtendWith(MockitoExtension.class)
class SearchMissCommandServiceTest {

    @Mock private SearchMissRepository searchMissRepository;

    @InjectMocks private SearchMissCommandService searchMissCommandService;

    @Captor private ArgumentCaptor<SearchMiss> saved;
    @Captor private ArgumentCaptor<Instant> cutoff;

    @Test
    @DisplayName("Terms are stored as the search compares them: lowercased, hyphens as spaces")
    void normalisesLikeTheSearch() {
        assertThat(SearchMissCommandService.normalise("  Mr.-Mime   Jr ")).isEqualTo("mr. mime jr");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "a", "123456789012345678901234567890123456789012345678901"})
    @DisplayName("Too short or too long terms are not stored")
    void dropsUnusableTerms(String term) {
        searchMissCommandService.record("Pokemon", term);

        verifyNoInteractions(searchMissRepository);
    }

    @Test
    @DisplayName("A known term is counted again without inserting")
    void countsKnownTermAgain() {
        when(searchMissRepository.incrementCount(eq("Pokemon"), eq("pikachuu"), any())).thenReturn(1);

        searchMissCommandService.record("Pokemon", "Pikachuu");

        verify(searchMissRepository, never()).save(any());
    }

    @Test
    @DisplayName("A new term is inserted")
    void insertsNewTerm() {
        when(searchMissRepository.count()).thenReturn(0L);

        searchMissCommandService.record("Move", "Flamethrowr");

        verify(searchMissRepository).save(saved.capture());
        assertThat(saved.getValue().getId().getResource()).isEqualTo("Move");
        assertThat(saved.getValue().getId().getTerm()).isEqualTo("flamethrowr");
        assertThat(saved.getValue().getMissCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("New terms stop being stored once the table is full")
    void stopsAtTheCap() {
        when(searchMissRepository.count()).thenReturn(SearchMissCommandService.MAX_ROWS);

        searchMissCommandService.record("Move", "flamethrowr");

        verify(searchMissRepository, never()).save(any());
    }

    @Test
    @DisplayName("The purge removes terms unseen for the retention period")
    void purgesStaleTerms() {
        searchMissCommandService.purgeStale();

        verify(searchMissRepository).deleteByLastSeenBefore(cutoff.capture());
        assertThat(cutoff.getValue()).isCloseTo(
                Instant.now().minus(SearchMissCommandService.RETENTION_DAYS, ChronoUnit.DAYS),
                within(1, ChronoUnit.MINUTES));
    }
}
