package com.poketeambuilder.controllers;

import com.poketeambuilder.dtos.front.pokemon.form.PokemonReadDto;
import com.poketeambuilder.dtos.front.pokemon.form.PokemonFilterDto;
import com.poketeambuilder.dtos.front.pokemon.form.PokemonSummaryDto;

import com.poketeambuilder.services.query.PokemonQueryService;

import com.poketeambuilder.utils.http.CatalogCacheControl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * Read-only catalog endpoints for Pokemon forms.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/pokemon")
public class PokemonController {

    private final PokemonQueryService pokemonQueryService;

    /** Paged Pokemon forms matching the filter. */
    @PostMapping("/filter")
    public ResponseEntity<Page<PokemonReadDto>> getPokemon(@PageableDefault(page = 0, size = 20, sort = "id", direction = Direction.ASC) Pageable pageable, @Valid @RequestBody PokemonFilterDto filter) {
        Page<PokemonReadDto> pokemon = pokemonQueryService.filterEntities(filter, pageable);
        return ResponseEntity.ok(pokemon);
    }

    /** Single Pokemon form by id (filter.id). */
    @PostMapping("/id")
    public ResponseEntity<PokemonReadDto> getPokemonById(@Valid @RequestBody PokemonFilterDto filter) {
        PokemonReadDto pokemon = pokemonQueryService.findById(filter.getId());
        return ResponseEntity.ok(pokemon);
    }

    /**
     * The default form of a species, by the species' PokéAPI slug: the data behind the Pokédex
     * page {@code /pokedex/pokemon/{speciesName}}. Cacheable for an hour.
     */
    @GetMapping("/species/{speciesName}")
    public ResponseEntity<PokemonReadDto> getDefaultFormBySpeciesName(@PathVariable String speciesName) {
        PokemonReadDto pokemon = pokemonQueryService.findDefaultFormBySpeciesName(speciesName);
        return ResponseEntity.ok().cacheControl(CatalogCacheControl.publicCatalog()).body(pokemon);
    }

    /** Paged Pokemon forms as lightweight summaries. */
    @PostMapping("/summaries")
    public ResponseEntity<Page<PokemonSummaryDto>> getPokemonSummaries(@PageableDefault(page = 0, size = 20, sort = "id", direction = Direction.ASC) Pageable pageable, @Valid @RequestBody PokemonFilterDto filter) {
        Page<PokemonSummaryDto> pokemonSummaries = pokemonQueryService.filterSummaries(filter, pageable);
        return ResponseEntity.ok(pokemonSummaries);
    }

    /** Count of Pokemon forms matching the filter. */
    @PostMapping("/count")
    public ResponseEntity<Long> getPokemonCount(@Valid @RequestBody PokemonFilterDto filter) {
        Long pokemonCount = pokemonQueryService.countFilteredEntities(filter);
        return ResponseEntity.ok(pokemonCount);
    }
}
