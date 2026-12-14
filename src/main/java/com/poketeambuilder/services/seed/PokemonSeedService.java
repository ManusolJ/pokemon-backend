package com.poketeambuilder.services.seed;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Comparator;

import com.poketeambuilder.entities.Type;
import com.poketeambuilder.entities.Move;
import com.poketeambuilder.entities.Ability;
import com.poketeambuilder.entities.Pokemon;
import com.poketeambuilder.entities.PokemonMove;
import com.poketeambuilder.entities.PokemonAbility;
import com.poketeambuilder.entities.PokemonSpecies;

import com.poketeambuilder.entities.compositeIDs.PokemonMoveId;

import com.poketeambuilder.dtos.front.admin.seed.SeedResultDto;

import com.poketeambuilder.dtos.pokeapi.pokemon.PokemonApiDto;
import com.poketeambuilder.dtos.pokeapi.common.PokeApiResource;
import com.poketeambuilder.dtos.pokeapi.type.PokemonTypeApiDto;
import com.poketeambuilder.dtos.pokeapi.move.PokemonMoveApiDto;
import com.poketeambuilder.dtos.pokeapi.move.VersionGroupDetail;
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

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.extern.slf4j.Slf4j;

/**
 * Seeds the {@code pokemon}, {@code pokemon_ability}, and {@code pokemon_move} tables from
 * PokeAPI. Cosmetic alt-forms (gmax, totem, cap variants, etc) are dropped to keep the table
 * focused on competitively-relevant forms.
 */
@Slf4j
@Service
public class PokemonSeedService {

    private static final String POKEMON_ENDPOINT = "/pokemon";
    private static final int NON_CANON_MOVE_ID_THRESHOLD = 10000;

    private static final Set<String> COSMETIC_FORM_SUFFIXES = Set.of(
            "-gmax",
            "-totem",
            "-eternamax",
            "-cap",
            "-cosplay",
            "-rock-star",
            "-belle",
            "-pop-star",
            "-phd",
            "-libre",
            "-starter"
    );

    private final PokemonMapper pokemonMapper;
    private final TypeRepository typeRepository;
    private final MoveRepository moveRepository;
    private final AbilityRepository abilityRepository;
    private final PokemonRepository pokemonRepository;
    private final SpeciesRepository speciesRepository;
    private final PokemonMoveRepository pokemonMoveRepository;
    private final PokemonAbilityRepository pokemonAbilityRepository;

    private final PokeApiClient pokeApiClient;
    private final GameDataWriter gameDataWriter;
    private final TransactionTemplate transactionTemplate;

    public PokemonSeedService(PokemonMapper pokemonMapper, TypeRepository typeRepository, MoveRepository moveRepository, AbilityRepository abilityRepository, PokemonRepository pokemonRepository,
                              SpeciesRepository speciesRepository, PokemonMoveRepository pokemonMoveRepository,
                              PokemonAbilityRepository pokemonAbilityRepository,
                              PokeApiClient pokeApiClient, GameDataWriter gameDataWriter, TransactionTemplate transactionTemplate) {
        this.pokeApiClient = pokeApiClient;
        this.gameDataWriter = gameDataWriter;
        this.pokemonMapper = pokemonMapper;
        this.typeRepository = typeRepository;
        this.moveRepository = moveRepository;
        this.abilityRepository = abilityRepository;
        this.pokemonRepository = pokemonRepository;
        this.speciesRepository = speciesRepository;
        this.transactionTemplate = transactionTemplate;
        this.pokemonMoveRepository = pokemonMoveRepository;
        this.pokemonAbilityRepository = pokemonAbilityRepository;
    }

    public SeedResultDto seed() {
        FetchResult fetched = fetchAll();

        FormsResult forms = transactionTemplate.execute(status -> persistForms(fetched.apiDtos(), fetched.errors()));
        log.info("Seeded {} pokemon ({} errors so far)", forms.saved(), forms.errors());

        // Only forms that were fetched and saved get their slots and learnsets rebuilt. Every
        // other form keeps the rows it already has, rather than losing them to a failed fetch.
        List<PokemonApiDto> savedDtos = fetched.apiDtos().stream()
                .filter(dto -> forms.savedIds().contains(dto.id()))
                .toList();

        PersistResult abilities = transactionTemplate.execute(status -> persistAbilities(savedDtos, forms.errors()));
        log.info("Seeded {} pokemon-ability entries ({} errors so far)", abilities.saved(), abilities.errors());

        PersistResult moves = transactionTemplate.execute(status -> persistMoves(savedDtos, abilities.errors()));
        log.info("Seeded {} pokemon-move entries ({} errors total)", moves.saved(), moves.errors());

        return SeedResultDto.of(forms.saved() + abilities.saved() + moves.saved(), moves.errors());
    }

    private FetchResult fetchAll() {
        List<PokeApiResource> resources = pokeApiClient.fetchAllResources(POKEMON_ENDPOINT);

        List<PokemonApiDto> pokemonDtos = new ArrayList<>();
        int errors = 0;

        for (PokeApiResource resource : resources) {
            try {
                PokemonApiDto dto = pokeApiClient.fetchResource(resource.url(), PokemonApiDto.class);
                if (!isCosmeticForm(dto)) {
                    pokemonDtos.add(dto);
                }
            } catch (Exception e) {
                errors++;
                log.error("Failed to fetch pokemon resource: {}", resource.url(), e);
            }
        }

        return new FetchResult(pokemonDtos, errors);
    }

    private FormsResult persistForms(List<PokemonApiDto> pokemonDtos, int initialErrors) {
        List<Pokemon> entities = new ArrayList<>();
        int errors = initialErrors;

        for (PokemonApiDto dto : pokemonDtos) {
            try {
                Pokemon pokemon = pokemonMapper.toEntity(dto);
                setSpecies(pokemon, dto);
                setTypes(pokemon, dto);
                entities.add(pokemon);
            } catch (Exception e) {
                errors++;
                log.error("Failed to map pokemon DTO: {}", dto.name(), e);
            }
        }

        pokemonRepository.saveAllAndFlush(entities);

        Set<Integer> savedIds = new HashSet<>();
        for (Pokemon pokemon : entities) {
            savedIds.add(pokemon.getId());
        }

        return new FormsResult(entities.size(), errors, savedIds);
    }

    private void setSpecies(Pokemon pokemon, PokemonApiDto dto) {
        Integer speciesId = dto.species().extractId();
        PokemonSpecies species = speciesRepository.getReferenceById(speciesId);
        pokemon.setSpecies(species);
    }

    private void setTypes(Pokemon pokemon, PokemonApiDto dto) {
        if (dto.types() == null || dto.types().isEmpty()) {
            throw new IllegalArgumentException("Pokemon must have at least one type: " + dto.name());
        }

        List<PokemonTypeApiDto> sorted = dto.types().stream()
                .sorted(Comparator.comparing(PokemonTypeApiDto::slot))
                .toList();

        Type primaryType = typeRepository.getReferenceById(sorted.getFirst().type().extractId());
        pokemon.setPrimaryType(primaryType);

        if (sorted.size() > 1) {
            Type secondaryType = typeRepository.getReferenceById(sorted.getLast().type().extractId());
            pokemon.setSecondaryType(secondaryType);
        }
    }

    /**
     * Rebuilds {@code pokemon_ability} for the forms in {@code pokemonDtos}, so slots PokeAPI has
     * since dropped don't linger. Only those forms' rows are deleted: a form whose fetch failed,
     * or whose ability list could not be mapped in full, keeps the slots it already had. A full
     * wipe would leave it with none, and every team using it would then fail the legality check.
     * The delete shares the refill's transaction, so readers keep the previous rows until the new
     * set commits and a failure rolls back to them.
     */
    private PersistResult persistAbilities(List<PokemonApiDto> pokemonDtos, int initialErrors) {
        List<PokemonAbility> entries = new ArrayList<>();
        Set<Integer> rebuiltIds = new HashSet<>();
        int errors = initialErrors;

        for (PokemonApiDto dto : pokemonDtos) {
            if (dto.abilities() == null) {
                errors++;
                log.error("Pokemon '{}' has null abilities list; keeping its stored abilities", dto.name());
                continue;
            }

            Pokemon pokemon = pokemonRepository.getReferenceById(dto.id());
            List<PokemonAbility> forPokemon = new ArrayList<>();
            boolean complete = true;

            for (PokemonAbilityApiDto abilityDto : dto.abilities()) {
                try {
                    Integer abilityId = abilityDto.ability().extractId();
                    Ability ability = abilityRepository.getReferenceById(abilityId);

                    forPokemon.add(PokemonAbility.builder()
                            .pokemon(pokemon)
                            .ability(ability)
                            .slot(abilityDto.slot())
                            .isHidden(abilityDto.isHidden())
                            .build());
                } catch (Exception e) {
                    complete = false;
                    log.error("Failed to map ability for pokemon {}: {}", dto.name(), abilityDto, e);
                }
            }

            if (!complete) {
                errors++;
                log.error("Keeping the stored abilities of pokemon '{}': its new list is incomplete", dto.name());
                continue;
            }

            rebuiltIds.add(dto.id());
            entries.addAll(forPokemon);
        }

        if (rebuiltIds.isEmpty()) {
            return new PersistResult(0, errors);
        }

        pokemonAbilityRepository.deleteByPokemonIdIn(rebuiltIds);
        pokemonAbilityRepository.saveAll(entries);

        return new PersistResult(entries.size(), errors);
    }

    /**
     * Rebuilds {@code pokemon_move} and {@code game_learnset} for the forms in {@code pokemonDtos}, the same way
     * {@link #persistAbilities} rebuilds ability slots. Moves skipped on purpose (non-canon ids,
     * moves not seeded) don't count as a failure; a move that fails to map keeps the form's
     * stored learnset.
     */
    private PersistResult persistMoves(List<PokemonApiDto> pokemonDtos, int initialErrors) {
        List<PokemonMove> entries = new ArrayList<>();
        List<GameLearnsets.Row> gameEntries = new ArrayList<>();
        Set<Integer> rebuiltIds = new HashSet<>();
        int errors = initialErrors;

        Set<Integer> seededMoveIds = Set.copyOf(moveRepository.findAllIds());

        for (PokemonApiDto dto : pokemonDtos) {
            if (dto.moves() == null) {
                errors++;
                log.error("Pokemon '{}' has null moves list; keeping its stored learnset", dto.name());
                continue;
            }

            Pokemon pokemon = pokemonRepository.getReferenceById(dto.id());
            List<PokemonMove> forPokemon = new ArrayList<>();
            List<GameLearnsets.Row> gameRowsForPokemon = new ArrayList<>();
            boolean complete = true;

            for (PokemonMoveApiDto moveDto : dto.moves()) {
                try {
                    Integer moveId = moveDto.move().extractId();

                    if (moveId == null || moveId > NON_CANON_MOVE_ID_THRESHOLD) {
                        continue;
                    }

                    if (!seededMoveIds.contains(moveId)) {
                        log.debug("Skipping move {} for pokemon {}: not in seeded move set",
                                moveDto.move().name(), dto.name());
                        continue;
                    }

                    Move move = moveRepository.getReferenceById(moveId);
                    GameLearnsets.addRows(gameRowsForPokemon, dto.id(), moveId, GameLearnsets.gamesOf(moveDto));

                    Map<String, VersionGroupDetail> latestByMethod = getLatestByMethod(moveDto);

                    for (VersionGroupDetail detail : latestByMethod.values()) {
                        String learnMethod = detail.moveLearnMethod().name();

                        forPokemon.add(PokemonMove.builder()
                                .id(new PokemonMoveId(dto.id(), moveId, learnMethod))
                                .pokemon(pokemon)
                                .move(move)
                                .levelLearnedAt(detail.levelLearnedAt())
                                .build());
                    }
                } catch (Exception e) {
                    complete = false;
                    log.error("Failed to map move for pokemon {}: {}", dto.name(), moveDto.move(), e);
                }
            }

            if (!complete) {
                errors++;
                log.error("Keeping the stored learnset of pokemon '{}': its new list is incomplete", dto.name());
                continue;
            }

            rebuiltIds.add(dto.id());
            entries.addAll(forPokemon);
            gameEntries.addAll(gameRowsForPokemon);
        }

        if (rebuiltIds.isEmpty()) {
            return new PersistResult(0, errors);
        }

        pokemonMoveRepository.deleteByPokemonIdIn(rebuiltIds);
        pokemonMoveRepository.saveAll(entries);
        gameDataWriter.replaceLearnsets(rebuiltIds, gameEntries);

        return new PersistResult(entries.size(), errors);
    }

    private Map<String, VersionGroupDetail> getLatestByMethod(PokemonMoveApiDto moveDto) {
        Map<String, VersionGroupDetail> latestByMethod = new HashMap<>();

        if (moveDto.versionGroupDetails() == null) {
            return latestByMethod;
        }

        for (VersionGroupDetail detail : moveDto.versionGroupDetails()) {
            if (detail.moveLearnMethod() == null) {
                continue;
            }

            String method = detail.moveLearnMethod().name();

            latestByMethod.merge(method, detail, (existing, candidate) -> {
                int existingOrder = existing.order() != null ? existing.order() : 0;
                int candidateOrder = candidate.order() != null ? candidate.order() : 0;
                return candidateOrder >= existingOrder ? candidate : existing;
            });
        }

        return latestByMethod;
    }

    private boolean isCosmeticForm(PokemonApiDto dto) {
        if (Boolean.TRUE.equals(dto.isDefault())) {
            return false;
        }
        String name = dto.name();
        return COSMETIC_FORM_SUFFIXES.stream().anyMatch(name::endsWith);
    }

    private record FetchResult(List<PokemonApiDto> apiDtos, int errors) {}

    private record PersistResult(int saved, int errors) {}

    private record FormsResult(int saved, int errors, Set<Integer> savedIds) {}
}
