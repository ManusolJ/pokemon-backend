package com.poketeambuilder.repositories;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.poketeambuilder.entities.Pokemon;

/** CRUD + specification queries for {@link Pokemon} (form-level) reference data. */
public interface PokemonRepository extends BaseRepository<Pokemon, Integer> {

    /**
     * Loads the default-form Pokemon for each supplied species id, with both type references
     * fetched. Used by the Pokedex listing to enrich each species summary with its canonical types and sprite.
     */
    @Query("""
            SELECT p FROM Pokemon p
            JOIN FETCH p.primaryType
            LEFT JOIN FETCH p.secondaryType
            WHERE p.species.id IN :speciesIds
              AND p.isDefaultForm = true
            """)
    List<Pokemon> findDefaultFormsBySpeciesIdIn(@Param("speciesIds") Collection<Integer> speciesIds);

    /**
     * Id of the default form of the species with this PokéAPI slug. Pokédex page URLs name the
     * species ({@code deoxys}), which is not always the default form's own name
     * ({@code deoxys-normal}).
     */
    @Query("SELECT p.id FROM Pokemon p WHERE p.species.name = :speciesName AND p.isDefaultForm = true")
    Optional<Integer> findDefaultFormIdBySpeciesName(@Param("speciesName") String speciesName);
}
