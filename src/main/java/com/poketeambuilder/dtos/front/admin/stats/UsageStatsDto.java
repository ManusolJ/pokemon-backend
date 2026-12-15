package com.poketeambuilder.dtos.front.admin.stats;

import java.time.Instant;
import java.util.List;

/**
 * Site usage for the admin dashboard, counted from the app's own tables. Days are UTC.
 *
 * @param days          length of the window, ending today, that {@code daily},
 *                      {@code teamsEdited} and {@code missedSearches} cover
 * @param activeUsers1d non-admin users who signed in or kept a session open in the last 24 hours
 * @param activeUsers7d the same over the last 7 days; sessions last 7 days, so
 *                      nothing older can be counted
 * @param teamsEdited   teams saved again after creation, last saved within the window
 */
public record UsageStatsDto(
    Instant generatedAt,
    int days,
    UsageTotalsDto totals,
    long activeUsers1d,
    long activeUsers7d,
    long teamsEdited,
    List<DailyUsageDto> daily,
    List<PokemonUsageDto> topPokemon,
    List<MissedSearchDto> missedSearches
) {}
