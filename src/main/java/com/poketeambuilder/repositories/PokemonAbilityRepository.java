package com.poketeambuilder.repositories;

import java.util.List;
import java.util.Collection;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import com.poketeambuilder.entities.Ability;
import com.poketeambuilder.entities.PokemonAbility;
import com.poketeambuilder.entities.compositeIDs.PokemonAbilityId;

/** CRUD + targeted reads for the {@link PokemonAbility} join table. */
public interface PokemonAbilityRepository extends BaseRepository<PokemonAbility, PokemonAbilityId> {

    /**
     * Loads every {@link PokemonAbility} row for the supplied Pokemon ids, with the
     * {@link Ability} already fetched. Single SQL statement;
     * used by the Pokemon listing read path to avoid an n+1 fetch over abilities.
     */
    @Query("""
            SELECT pa FROM PokemonAbility pa
            JOIN FETCH pa.ability
            WHERE pa.id.pokemonId IN :pokemonIds
            """)
    List<PokemonAbility> findByPokemonIdInWithAbility(@Param("pokemonIds") Collection<Integer> pokemonIds);

    /** Whether the given form actually has the given ability. Guards team saves against illegal pairings. */
    boolean existsByIdPokemonIdAndIdAbilityId(Integer pokemonId, Integer abilityId);

    /**
     * Deletes the ability slots of the given forms only. The seed rebuilds slots per form with
     * this, so a form it could not fetch keeps the slots it already had.
     */
    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM PokemonAbility pa WHERE pa.id.pokemonId IN :pokemonIds")
    int deleteByPokemonIdIn(@Param("pokemonIds") Collection<Integer> pokemonIds);
}
