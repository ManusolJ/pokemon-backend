package com.poketeambuilder.controllers;

import com.poketeambuilder.dtos.front.move.MoveEmbedDto;
import com.poketeambuilder.dtos.front.move.MoveFilterDto;
import com.poketeambuilder.dtos.front.move.MoveReadDto;
import com.poketeambuilder.dtos.front.move.MoveSummaryDto;

import com.poketeambuilder.services.query.MoveQueryService;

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
 * Read-only catalog endpoints for moves.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/moves")
public class MoveController {

    private final MoveQueryService moveQueryService;

    /** Paged moves matching the filter (full read shape). */
    @PostMapping("/filter")
    public ResponseEntity<Page<MoveReadDto>> getMoves(
            @PageableDefault(page = 0, size = 20, sort = "id", direction = Direction.ASC) Pageable pageable,
            @Valid @RequestBody MoveFilterDto filter) {
        Page<MoveReadDto> moves = moveQueryService.filterEntities(filter, pageable);
        return ResponseEntity.ok(moves);
    }

    /** Paged moves as lightweight summaries. */
    @PostMapping("/summaries")
    public ResponseEntity<Page<MoveSummaryDto>> getMoveSummaries(
            @PageableDefault(page = 0, size = 20, sort = "id", direction = Direction.ASC) Pageable pageable,
            @Valid @RequestBody MoveFilterDto filter) {
        Page<MoveSummaryDto> summaries = moveQueryService.filterSummaries(filter, pageable);
        return ResponseEntity.ok(summaries);
    }

    /** Single move by id (filter.id). */
    @PostMapping("/id")
    public ResponseEntity<MoveReadDto> getMoveById(@Valid @RequestBody MoveFilterDto filter) {
        MoveReadDto move = moveQueryService.findById(filter.getId());
        return ResponseEntity.ok(move);
    }

    /** Single move by its PokéAPI slug, e.g. {@code swords-dance}. Cacheable for an hour. */
    @GetMapping("/name/{name}")
    public ResponseEntity<MoveReadDto> getMoveByName(@PathVariable String name) {
        MoveReadDto move = moveQueryService.findByName(name);
        return ResponseEntity.ok().cacheControl(CatalogCacheControl.publicCatalog()).body(move);
    }

    /** Count of moves matching the filter. */
    @PostMapping("/count")
    public ResponseEntity<Long> getMoveCount(@Valid @RequestBody MoveFilterDto filter) {
        long count = moveQueryService.countFilteredEntities(filter);
        return ResponseEntity.ok(count);
    }

    /** Paged learn-set entries for a given Pokemon (move + learn-method embed). */
    @GetMapping("/pokemon/{pokemonId}")
    public ResponseEntity<Page<MoveEmbedDto>> getMovesByPokemon(
            @PageableDefault(page = 0, size = 50, sort = "id.moveId", direction = Direction.ASC) Pageable pageable,
            @PathVariable Integer pokemonId) {
        Page<MoveEmbedDto> embeds = moveQueryService.filterEmbeds(pokemonId, pageable);
        return ResponseEntity.ok(embeds);
    }
}