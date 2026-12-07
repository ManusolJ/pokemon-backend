package com.poketeambuilder.dtos.front.admin.stats;

/** How many teams include a Pokémon form. */
public record PokemonUsageDto(
    int pokemonId,
    String name,
    long teams
) {}
