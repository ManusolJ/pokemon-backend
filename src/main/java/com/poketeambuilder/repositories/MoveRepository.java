package com.poketeambuilder.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.poketeambuilder.entities.Move;

import com.poketeambuilder.repositories.projections.CatalogEntryProjection;

/** CRUD + specification queries for {@link Move} reference data. */
public interface MoveRepository extends BaseRepository<Move, Integer> {

    /**
     * Returns just the ids of every persisted move. Used by the seed pipeline to do a
     * cheap "is this move id known?" membership check without loading entities.
     */
    @Query("SELECT m.id FROM Move m")
    List<Integer> findAllIds();

    /** Id of the move with this PokéAPI slug, e.g. {@code swords-dance}. */
    @Query("SELECT m.id FROM Move m WHERE m.name = :name")
    Optional<Integer> findIdByName(@Param("name") String name);

    /** Id and slug of every move, by id. Backs the catalog index the sitemap is built from. */
    @Query("SELECT m.id AS id, m.name AS name FROM Move m ORDER BY m.id")
    List<CatalogEntryProjection> findCatalogEntries();
}
