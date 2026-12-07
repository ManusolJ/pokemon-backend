package com.poketeambuilder.dtos.front.catalog;

/** A catalog row's id and PokéAPI slug. */
public record CatalogEntryDto(
    int id,
    String name
) {}
