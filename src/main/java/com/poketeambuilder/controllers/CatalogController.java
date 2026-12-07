package com.poketeambuilder.controllers;

import com.poketeambuilder.dtos.front.catalog.CatalogIndexDto;

import com.poketeambuilder.services.query.CatalogIndexQueryService;

import com.poketeambuilder.utils.http.CatalogCacheControl;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/**
 * Read-only endpoints about the catalog as a whole, rooted at {@code /api/catalog}.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CatalogIndexQueryService catalogIndexQueryService;

    /** Every species and move with a Pokédex page, by id and slug. Cacheable for an hour. */
    @GetMapping("/index")
    public ResponseEntity<CatalogIndexDto> getIndex() {
        return ResponseEntity.ok()
                .cacheControl(CatalogCacheControl.publicCatalog())
                .body(catalogIndexQueryService.index());
    }
}
