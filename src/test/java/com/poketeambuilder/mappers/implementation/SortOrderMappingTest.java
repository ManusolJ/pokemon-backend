package com.poketeambuilder.mappers.implementation;

import com.poketeambuilder.entities.Pokemon;
import com.poketeambuilder.entities.PokemonSpecies;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The entities call the Pokédex position {@code sortOrder}; the read DTOs call it {@code order}.
 * MapStruct leaves a target it can't match unset rather than failing, so without an explicit
 * mapping every response carried {@code "order": null}.
 */
class SortOrderMappingTest {

    private final PokemonMapper pokemonMapper = new PokemonMapperImpl();
    private final SpeciesMapper speciesMapper = new SpeciesMapperImpl();

    @Test
    @DisplayName("A form's sort order reaches both its read and summary shapes")
    void pokemonOrderIsMapped() {
        Pokemon garchomp = Pokemon.builder().id(445).name("garchomp").sortOrder(552).build();

        assertThat(pokemonMapper.toReadDto(garchomp).order()).isEqualTo(552);
        assertThat(pokemonMapper.toSummaryDto(garchomp).order()).isEqualTo(552);
    }

    @Test
    @DisplayName("A species' sort order reaches its read and summary shapes")
    void speciesOrderIsMapped() {
        PokemonSpecies garchomp = PokemonSpecies.builder().id(445).name("garchomp").sortOrder(552).build();

        assertThat(speciesMapper.toReadDto(garchomp).order()).isEqualTo(552);
        assertThat(speciesMapper.toSummaryDto(garchomp).order()).isEqualTo(552);
    }

    @Test
    @DisplayName("A form with no Pokédex position (megas, alternate forms) reads as null")
    void missingOrderStaysNull() {
        Pokemon mega = Pokemon.builder().id(10034).name("charizard-mega-x").build();

        assertThat(pokemonMapper.toReadDto(mega).order()).isNull();
    }
}
