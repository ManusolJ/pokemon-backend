package com.poketeambuilder.services.stats;

import com.poketeambuilder.dtos.front.admin.stats.UsageStatsDto.DailyCounts;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.Mockito.mock;

class UsageStatsQueryServiceTest {

    @Test
    @DisplayName("The daily series has every day of the window, with 0 on quiet days")
    void dailySeriesFillsQuietDays() {
        LocalDate first = LocalDate.of(2026, 12, 1);
        LocalDate last = LocalDate.of(2026, 12, 3);

        List<DailyCounts> series = UsageStatsQueryService.dailySeries(first, last,
                Map.of(first, 2L), Map.of(last, 5L), Map.of());

        assertThat(series).containsExactly(
                new DailyCounts(first, 2, 0, 0),
                new DailyCounts(first.plusDays(1), 0, 0, 0),
                new DailyCounts(last, 0, 5, 0));
    }

    @Test
    @DisplayName("Windows outside 1 to 90 days are refused")
    void refusesOutOfRangeWindows() {
        UsageStatsQueryService service = new UsageStatsQueryService(mock(JdbcTemplate.class));

        assertThatThrownBy(() -> service.stats(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.stats(91)).isInstanceOf(IllegalArgumentException.class);
    }
}
