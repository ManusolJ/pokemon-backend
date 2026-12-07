package com.poketeambuilder.dtos.front.admin.stats;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Site usage counted from the app's own tables, for the admin dashboard. Days are UTC.
 *
 * @param days            length of the window that {@code daily}, {@code active*} and
 *                        {@code missedSearches} cover, ending today
 * @param activeUsers1d   signed-in users seen in the last 24 hours
 * @param activeUsers7d   signed-in users seen in the last 7 days (sessions last 7 days, so
 *                        nothing older can be counted)
 * @param teamsEdited     teams saved again after creation within the window
 */
public record UsageStatsDto(
    Instant generatedAt,
    int days,
    Totals totals,
    long activeUsers1d,
    long activeUsers7d,
    long teamsEdited,
    List<DailyCounts> daily,
    List<PokemonUsage> topPokemon,
    List<MissedSearch> missedSearches
) {

    public record Totals(long users, long teams, long publicTeams, long likes) {}

    public record DailyCounts(LocalDate day, long registrations, long teamsCreated, long likes) {}

    /** How many teams include the form. */
    public record PokemonUsage(int pokemonId, String name, long teams) {}

    public record MissedSearch(String resource, String term, long count, Instant lastSeen) {}
}
