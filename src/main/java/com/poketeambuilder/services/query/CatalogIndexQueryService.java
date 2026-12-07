package com.poketeambuilder.services.query;

import com.poketeambuilder.dtos.front.catalog.CatalogEntryDto;
import com.poketeambuilder.dtos.front.catalog.CatalogIndexDto;

import com.poketeambuilder.repositories.MoveRepository;
import com.poketeambuilder.repositories.SpeciesRepository;
import com.poketeambuilder.repositories.projections.CatalogEntryProjection;

import java.util.List;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * The list of Pokédex pages: every species and every move, by id and slug.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogIndexQueryService {

    private final MoveRepository moveRepository;
    private final SpeciesRepository speciesRepository;

    /** Species and moves, each ordered by id. */
    public CatalogIndexDto index() {
        return new CatalogIndexDto(
                toEntries(speciesRepository.findCatalogEntries()),
                toEntries(moveRepository.findCatalogEntries()));
    }

    private static List<CatalogEntryDto> toEntries(List<CatalogEntryProjection> rows) {
        return rows.stream().map(row -> new CatalogEntryDto(row.getId(), row.getName())).toList();
    }
}
