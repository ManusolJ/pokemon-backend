package com.poketeambuilder.services.seed;

import java.util.List;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.dtos.front.admin.seed.SeedResultDto;
import com.poketeambuilder.dtos.pokeapi.pokedex.PokedexApiDto;
import com.poketeambuilder.dtos.pokeapi.common.PokeApiResource;

import com.poketeambuilder.services.command.PokeApiClient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class GameAvailabilitySeedServiceTest {

    @Mock private PokeApiClient pokeApiClient;
    @Mock private GameDataWriter gameDataWriter;
    @Mock private TransactionTemplate transactionTemplate;

    private GameAvailabilitySeedService service;

    @BeforeEach
    void setUp() {
        service = new GameAvailabilitySeedService(pokeApiClient, gameDataWriter, transactionTemplate);
        when(transactionTemplate.execute(any())).thenAnswer(call ->
                call.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
    }

    @Test
    @DisplayName("Champions species come from PokeAPI's Champions Pokedex; SV species from the SV learnsets")
    void writesBothGames() {
        when(pokeApiClient.fetchResource(GameAvailabilitySeedService.CHAMPIONS_POKEDEX, PokedexApiDto.class))
                .thenReturn(new PokedexApiDto("champions", List.of(entry(727), entry(445))));
        when(gameDataWriter.replaceSpeciesFromLearnsets(Game.SV)).thenReturn(700);
        when(gameDataWriter.replaceSpecies(Game.CHAMPIONS, List.of(727, 445))).thenReturn(2);

        SeedResultDto result = service.seed();

        assertThat(result.entriesAdded()).isEqualTo(702);
        assertThat(result.errors()).isZero();
    }

    @Test
    @DisplayName("When the Pokedex can't be fetched, the stored Champions species are kept")
    void failedFetchKeepsChampions() {
        when(pokeApiClient.fetchResource(GameAvailabilitySeedService.CHAMPIONS_POKEDEX, PokedexApiDto.class))
                .thenThrow(new IllegalStateException("PokeAPI is down"));

        SeedResultDto result = service.seed();

        verify(gameDataWriter, never()).replaceSpecies(eq(Game.CHAMPIONS), any());
        verify(gameDataWriter).replaceSpeciesFromLearnsets(Game.SV);
        assertThat(result.errors()).isEqualTo(1);
    }

    private static PokedexApiDto.Entry entry(int speciesId) {
        return new PokedexApiDto.Entry(new PokeApiResource("x", "https://pokeapi.co/api/v2/pokemon-species/" + speciesId + "/"));
    }
}
