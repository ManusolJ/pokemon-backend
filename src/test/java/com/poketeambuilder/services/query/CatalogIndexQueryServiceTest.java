package com.poketeambuilder.services.query;

import com.poketeambuilder.dtos.front.catalog.CatalogEntryDto;
import com.poketeambuilder.dtos.front.catalog.CatalogIndexDto;

import com.poketeambuilder.repositories.MoveRepository;
import com.poketeambuilder.repositories.SpeciesRepository;
import com.poketeambuilder.repositories.projections.CatalogEntryProjection;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogIndexQueryServiceTest {

    @Mock private MoveRepository moveRepository;
    @Mock private SpeciesRepository speciesRepository;

    @InjectMocks private CatalogIndexQueryService catalogIndexQueryService;

    @Test
    @DisplayName("Lists species and moves by id and slug")
    void listsSpeciesAndMoves() {
        when(speciesRepository.findCatalogEntries()).thenReturn(List.of(entry(445, "garchomp")));
        when(moveRepository.findCatalogEntries()).thenReturn(List.of(entry(14, "swords-dance")));

        CatalogIndexDto index = catalogIndexQueryService.index();

        assertThat(index.pokemon()).containsExactly(new CatalogEntryDto(445, "garchomp"));
        assertThat(index.moves()).containsExactly(new CatalogEntryDto(14, "swords-dance"));
    }

    private static CatalogEntryProjection entry(int id, String name) {
        return new CatalogEntryProjection() {
            @Override
            public Integer getId() {
                return id;
            }

            @Override
            public String getName() {
                return name;
            }
        };
    }
}
