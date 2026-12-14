package com.poketeambuilder.services.seed;

import java.util.List;
import java.util.Objects;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.dtos.front.admin.seed.SeedResultDto;
import com.poketeambuilder.dtos.pokeapi.pokedex.PokedexApiDto;

import com.poketeambuilder.services.command.PokeApiClient;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Fills {@code species_game}: which species each game has. Runs after the Pokemon import,
 * because Scarlet/Violet availability is read off the learnsets that import just wrote.
 * Champions availability is PokeAPI's Champions Pokedex. If that can't be fetched, the
 * Champions rows already stored are kept.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GameAvailabilitySeedService {

    static final String CHAMPIONS_POKEDEX = "/pokedex/champions/";

    private final PokeApiClient pokeApiClient;
    private final GameDataWriter gameDataWriter;
    private final TransactionTemplate transactionTemplate;

    public SeedResultDto seed() {
        int errors = 0;
        List<Integer> championsSpecies = null;

        try {
            PokedexApiDto pokedex = pokeApiClient.fetchResource(CHAMPIONS_POKEDEX, PokedexApiDto.class);
            championsSpecies = pokedex.pokemonEntries().stream()
                    .map(entry -> entry.pokemonSpecies().extractId())
                    .filter(Objects::nonNull)
                    .toList();
        } catch (Exception e) {
            errors++;
            log.error("Couldn't fetch the Champions Pokedex; keeping the stored Champions species", e);
        }

        List<Integer> champions = championsSpecies;
        Integer written = transactionTemplate.execute(status -> {
            int rows = gameDataWriter.replaceSpeciesFromLearnsets(Game.SV);
            if (champions != null) {
                rows += gameDataWriter.replaceSpecies(Game.CHAMPIONS, champions);
            }
            return rows;
        });

        log.info("Seeded {} species-game entries ({} errors)", written, errors);
        return SeedResultDto.of(written == null ? 0 : written, errors);
    }
}
