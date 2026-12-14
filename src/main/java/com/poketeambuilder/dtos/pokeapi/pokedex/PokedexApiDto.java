package com.poketeambuilder.dtos.pokeapi.pokedex;

import java.util.List;

import com.poketeambuilder.dtos.pokeapi.common.PokeApiResource;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** A PokeAPI Pokedex: only the species it lists are read. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokedexApiDto(
        @JsonProperty("name") String name,
        @JsonProperty("pokemon_entries") List<Entry> pokemonEntries
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Entry(@JsonProperty("pokemon_species") PokeApiResource pokemonSpecies) {}
}
