package com.poketeambuilder.services.query;

import com.poketeambuilder.utils.enums.UserRole;
import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto;
import com.poketeambuilder.dtos.front.admin.stats.DailyUsageDto;

import com.poketeambuilder.mappers.implementation.SearchMissMapper;

import com.poketeambuilder.repositories.TeamRepository;
import com.poketeambuilder.repositories.UserRepository;
import com.poketeambuilder.repositories.TeamLikeRepository;
import com.poketeambuilder.repositories.SearchMissRepository;
import com.poketeambuilder.repositories.TeamPokemonRepository;
import com.poketeambuilder.repositories.RefreshTokenRepository;

import com.poketeambuilder.infrastructure.exceptions.InvalidInputException;

import java.util.List;
import java.util.Map;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsageStatsQueryServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private TeamLikeRepository teamLikeRepository;
    @Mock private SearchMissRepository searchMissRepository;
    @Mock private TeamPokemonRepository teamPokemonRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private SearchMissMapper searchMissMapper;

    @InjectMocks private UsageStatsQueryService usageStatsQueryService;

    @Test
    @DisplayName("Instants are counted on their UTC day, whatever the server's zone")
    void countsPerUtcDay() {
        Map<LocalDate, Long> counts = UsageStatsQueryService.countPerDay(List.of(
                Instant.parse("2026-12-06T23:59:59Z"),
                Instant.parse("2026-12-07T00:00:00Z"),
                Instant.parse("2026-12-07T18:30:00Z")));

        assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.of(
                LocalDate.of(2026, 12, 6), 1L,
                LocalDate.of(2026, 12, 7), 2L));
    }

    @Test
    @DisplayName("The daily series has every day of the window, with 0 on quiet days")
    void dailySeriesFillsQuietDays() {
        LocalDate first = LocalDate.of(2026, 12, 1);
        LocalDate last = LocalDate.of(2026, 12, 3);

        List<DailyUsageDto> series = UsageStatsQueryService.dailySeries(first, last,
                Map.of(first, 2L), Map.of(last, 5L), Map.of());

        assertThat(series).containsExactly(
                new DailyUsageDto(first, 2, 0, 0),
                new DailyUsageDto(first.plusDays(1), 0, 0, 0),
                new DailyUsageDto(last, 0, 5, 0));
    }

    @Test
    @DisplayName("Puts the repository counts together for the requested window")
    void assemblesTheStats() {
        Instant today = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        when(userRepository.countByDeletedAtIsNull()).thenReturn(12L);
        when(teamRepository.count()).thenReturn(30L);
        when(teamRepository.countByIsPublicTrue()).thenReturn(9L);
        when(teamLikeRepository.count()).thenReturn(4L);
        when(userRepository.findCreatedAtSince(any())).thenReturn(List.of(today.plusSeconds(60)));
        when(teamRepository.findCreatedAtSince(any())).thenReturn(List.of());
        when(teamLikeRepository.findCreatedAtSince(any())).thenReturn(List.of());
        when(teamRepository.countEditedSince(any())).thenReturn(3L);
        when(refreshTokenRepository.countUsersIssuedTokensSince(any(), eq(UserRole.ADMIN))).thenReturn(2L, 5L);
        when(teamPokemonRepository.findMostUsedPokemon(any())).thenReturn(List.of());
        when(searchMissRepository.findByLastSeenGreaterThanEqual(any(), any())).thenReturn(List.of());

        UsageStatsDto stats = usageStatsQueryService.stats(7);

        assertThat(stats.totals().users()).isEqualTo(12);
        assertThat(stats.totals().publicTeams()).isEqualTo(9);
        assertThat(stats.activeUsers1d()).isEqualTo(2);
        assertThat(stats.activeUsers7d()).isEqualTo(5);
        assertThat(stats.teamsEdited()).isEqualTo(3);
        assertThat(stats.daily()).hasSize(7);
        assertThat(stats.daily().getLast().registrations()).isEqualTo(1);
    }

    @Test
    @DisplayName("Windows outside 1 to 90 days are refused")
    void refusesOutOfRangeWindows() {
        assertThatThrownBy(() -> usageStatsQueryService.stats(0)).isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> usageStatsQueryService.stats(91)).isInstanceOf(InvalidInputException.class);
    }
}
