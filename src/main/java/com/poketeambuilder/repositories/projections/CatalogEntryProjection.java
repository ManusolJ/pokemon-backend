package com.poketeambuilder.repositories.projections;

/**
 * Id and PokéAPI slug of a catalog row (species, move). Enough to build the site's page URLs
 * without loading the entities.
 */
public interface CatalogEntryProjection {

    Integer getId();

    /** PokéAPI slug, e.g. {@code garchomp} or {@code swords-dance}. */
    String getName();
}
