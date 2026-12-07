package com.poketeambuilder.dtos.front.catalog;

import java.util.List;

/**
 * Every species and move that has a Pokédex page, by id. The frontend edge worker uses it to
 * build the sitemap, redirect old numeric URLs to name URLs, and answer 404 for unknown names.
 */
public record CatalogIndexDto(
    List<CatalogEntryDto> pokemon,
    List<CatalogEntryDto> moves
) {}
