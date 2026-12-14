package com.poketeambuilder.services.seed;

import java.util.List;
import java.util.Arrays;
import java.util.Collection;

import com.poketeambuilder.entities.Pokemon;

import com.poketeambuilder.dtos.front.admin.seed.SeedResultDto;

import com.poketeambuilder.dtos.pokeapi.pokemon.PokemonApiDto;
import com.poketeambuilder.dtos.pokeapi.common.PokeApiResource;
import com.poketeambuilder.dtos.pokeapi.type.PokemonTypeApiDto;
import com.poketeambuilder.dtos.pokeapi.ability.PokemonAbilityApiDto;

import com.poketeambuilder.mappers.implementation.PokemonMapper;

import com.poketeambuilder.repositories.MoveRepository;
import com.poketeambuilder.repositories.TypeRepository;
import com.poketeambuilder.repositories.AbilityRepository;
import com.poketeambuilder.repositories.PokemonRepository;
import com.poketeambuilder.repositories.SpeciesRepository;
import com.poketeambuilder.repositories.PokemonMoveRepository;
import com.poketeambuilder.repositories.PokemonAbilityRepository;

import com.poketeambuilder.services.command.PokeApiClient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.eq;

/**
 * Guards the per-form rebuild of {@code pokemon_ability} and {@code pokemon_move}: a form the
 * seed could not fetch, or could not map in full, must keep the rows it already has.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PokemonSeedServiceTest {

    private static final String BASE = "https://pokeapi.co/api/v2/pokemon/";

    @Mock private PokemonMapper pokemonMapper;
    @Mock private TypeRepository typeRepository;
    @Mock private MoveRepository moveRepository;
    @Mock private AbilityRepository abilityRepository;
    @Mock private PokemonRepository pokemonRepository;
    @Mock private SpeciesRepository speciesRepository;
    @Mock private PokemonMoveRepository pokemonMoveRepository;
    @Mock private PokemonAbilityRepository pokemonAbilityRepository;
    @Mock private PokeApiClient pokeApiClient;
    @Mock private GameDataWriter gameDataWriter;
    @Mock private TransactionTemplate transactionTemplate;

    private PokemonSeedService service;

    @BeforeEach
    void setUp() {
        service = new PokemonSeedService(pokemonMapper, typeRepository, moveRepository, abilityRepository,
                pokemonRepository, speciesRepository, pokemonMoveRepository, pokemonAbilityRepository,
                pokeApiClient, gameDataWriter, transactionTemplate);

        when(transactionTemplate.execute(any())).thenAnswer(invocation ->
                invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        when(pokemonMapper.toEntity(any())).thenAnswer(invocation ->
                Pokemon.builder().id(invocation.<PokemonApiDto>getArgument(0).id()).build());
        when(moveRepository.findAllIds()).thenReturn(List.of());
    }

    @Test
    @DisplayName("A failed fetch leaves that form's abilities and moves alone")
    void failedFetchKeepsStoredRows() {
        listResources(1, 2, 3);
        fetchReturns(1, pokemon(1, ability(65)));
        when(pokeApiClient.fetchResource(eq(BASE + 2 + "/"), eq(PokemonApiDto.class)))
                .thenThrow(new IllegalStateException("PokeAPI timed out"));
        fetchReturns(3, pokemon(3, ability(34)));

        SeedResultDto result = service.seed();

        assertThat(rebuiltAbilityIds()).containsExactlyInAnyOrder(1, 3);
        assertThat(rebuiltMoveIds()).containsExactlyInAnyOrder(1, 3);
        verify(pokemonAbilityRepository, never()).deleteAllInBatch();
        verify(pokemonMoveRepository, never()).deleteAllInBatch();
        assertThat(result.errors()).isEqualTo(1);
    }

    @Test
    @DisplayName("A form whose ability list cannot be mapped in full keeps its stored abilities")
    void incompleteAbilityListKeepsStoredRows() {
        listResources(1, 2);
        fetchReturns(1, pokemon(1, ability(65)));
        fetchReturns(2, pokemon(2, new PokemonAbilityApiDto(1, null, false)));

        SeedResultDto result = service.seed();

        assertThat(rebuiltAbilityIds()).containsExactly(1);
        assertThat(rebuiltMoveIds()).containsExactlyInAnyOrder(1, 2);
        assertThat(result.errors()).isEqualTo(1);
    }

    @Test
    @DisplayName("Nothing is deleted when no form could be fetched")
    void nothingFetchedDeletesNothing() {
        listResources(1);
        when(pokeApiClient.fetchResource(anyString(), eq(PokemonApiDto.class)))
                .thenThrow(new IllegalStateException("PokeAPI is down"));

        service.seed();

        verify(pokemonAbilityRepository, never()).deleteByPokemonIdIn(any());
        verify(pokemonMoveRepository, never()).deleteByPokemonIdIn(any());
    }

    private void listResources(int... ids) {
        List<PokeApiResource> resources = Arrays.stream(ids)
                .mapToObj(id -> new PokeApiResource("pokemon-" + id, BASE + id + "/"))
                .toList();
        when(pokeApiClient.fetchAllResources("/pokemon")).thenReturn(resources);
    }

    private void fetchReturns(int id, PokemonApiDto dto) {
        when(pokeApiClient.fetchResource(eq(BASE + id + "/"), eq(PokemonApiDto.class))).thenReturn(dto);
    }

    @SuppressWarnings("unchecked")
    private Collection<Integer> rebuiltAbilityIds() {
        ArgumentCaptor<Collection<Integer>> ids = ArgumentCaptor.forClass(Collection.class);
        verify(pokemonAbilityRepository).deleteByPokemonIdIn(ids.capture());
        return ids.getValue();
    }

    @SuppressWarnings("unchecked")
    private Collection<Integer> rebuiltMoveIds() {
        ArgumentCaptor<Collection<Integer>> ids = ArgumentCaptor.forClass(Collection.class);
        verify(pokemonMoveRepository).deleteByPokemonIdIn(ids.capture());
        return ids.getValue();
    }

    private static PokemonAbilityApiDto ability(int id) {
        return new PokemonAbilityApiDto(1, new PokeApiResource("ability-" + id, "https://pokeapi.co/api/v2/ability/" + id + "/"), false);
    }

    private static PokemonApiDto pokemon(int id, PokemonAbilityApiDto ability) {
        PokemonTypeApiDto type = new PokemonTypeApiDto(1, new PokeApiResource("normal", "https://pokeapi.co/api/v2/type/1/"));
        return new PokemonApiDto(id, "pokemon-" + id, id, 10, 100, null,
                new PokeApiResource("species-" + id, "https://pokeapi.co/api/v2/pokemon-species/" + id + "/"),
                List.of(type), List.of(), List.of(), List.of(ability), true);
    }
}
