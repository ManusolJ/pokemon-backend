package com.poketeambuilder.repositories.projections;

/**
 * How many teams include a Pokémon form, for the admin usage stats.
 */
public interface PokemonUsageProjection {

    Integer getPokemonId();

    /** PokéAPI slug of the form, e.g. {@code garchomp}. */
    String getName();

    /** Distinct teams that include the form at least once. */
    Long getTeams();
}
