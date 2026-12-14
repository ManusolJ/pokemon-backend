package com.poketeambuilder.services.query;

import com.poketeambuilder.utils.specification.GameSpecifications;

import java.util.List;

import com.poketeambuilder.entities.Move;
import com.poketeambuilder.entities.PokemonMove;

import com.poketeambuilder.dtos.front.move.MoveEmbedDto;
import com.poketeambuilder.dtos.front.move.MoveReadDto;
import com.poketeambuilder.dtos.front.move.MoveFilterDto;
import com.poketeambuilder.dtos.front.move.MoveSummaryDto;

import com.poketeambuilder.mappers.common.ReadMapper;
import com.poketeambuilder.mappers.implementation.MoveMapper;
import com.poketeambuilder.mappers.implementation.PokemonMoveMapper;

import com.poketeambuilder.infrastructure.exceptions.ResourceNotFoundException;

import com.poketeambuilder.repositories.BaseRepository;
import com.poketeambuilder.repositories.MoveRepository;
import com.poketeambuilder.repositories.PokemonMoveRepository;

import com.poketeambuilder.utils.enums.MoveCategory;
import com.poketeambuilder.utils.enums.SearchOperation;
import com.poketeambuilder.utils.pagination.SortRules;
import com.poketeambuilder.utils.specification.SpecificationBuilder;

import com.poketeambuilder.services.command.SearchMissCommandService;

import org.springframework.cache.CacheManager;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.persistence.criteria.CriteriaQuery;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Read access to {@link Move}. Always JOIN-FETCHes the {@code type} since every read DTO
 * embeds it. The {@link #filterEmbeds(Integer, Pageable)} variant pages the
 * {@code pokemon_move} join for the "moves learnable by Pokemon X" endpoint.
 */
@Service
@Validated
public class MoveQueryService extends AbstractQueryService<Move, Integer, MoveFilterDto, MoveReadDto> {

    private static final String FIELD_ID = "id";
    private static final String FIELD_NAME = "name";
    private static final String FIELD_TYPE_ID = "type.id";
    private static final String FIELD_POWER = "power";
    private static final String FIELD_CATEGORY = "category";
    private static final String FIELD_PRIORITY = "priority";
    private static final String FIELD_ACCURACY = "accuracy";

    private final MoveMapper moveMapper;
    private final MoveRepository moveRepository;
    private final PokemonMoveMapper pokemonMoveMapper;
    private final PokemonMoveRepository pokemonMoveRepository;
    private final SearchMissCommandService searchMissCommandService;

    public MoveQueryService(CacheManager cacheManager, MoveMapper moveMapper, MoveRepository moveRepository,
                            PokemonMoveMapper pokemonMoveMapper, PokemonMoveRepository pokemonMoveRepository,
            SearchMissCommandService searchMissCommandService) {
        super(cacheManager);
        this.moveMapper = moveMapper;
        this.moveRepository = moveRepository;
        this.pokemonMoveMapper = pokemonMoveMapper;
        this.pokemonMoveRepository = pokemonMoveRepository;
        this.searchMissCommandService = searchMissCommandService;
    }

    @Override
    protected void onMissedSearch(String term) {
        searchMissCommandService.record(getEntityName(), term);
    }

    @Override
    protected String getEntityName() {
        return "Move";
    }

    @Override
    protected String getCacheName() {
        return "moves";
    }

    @Override
    protected ReadMapper<Move, MoveReadDto> getMapper() {
        return moveMapper;
    }

    @Override
    protected BaseRepository<Move, Integer> getRepository() {
        return moveRepository;
    }

    @Override
    protected void applyFetches(Root<Move> root, CriteriaQuery<?> query) {
        root.fetch("type");
    }

    /** The move with this PokéAPI slug, e.g. {@code swords-dance}. */
    public MoveReadDto findByName(@NotNull String name) {
        Integer id = moveRepository.findIdByName(name)
                .orElseThrow(() -> new ResourceNotFoundException(String.format("Move '%s' not found", name)));
        return findById(id);
    }

    /** Compact projection for embed / picker use cases. */
    public Page<MoveSummaryDto> filterSummaries(@Valid @NotNull MoveFilterDto filter, @NotNull Pageable pageable) {
        return filterAndMap(filter, pageable, moveMapper::toSummaryDto);
    }

    /** Pages the move list scoped to the given Pokemon, with learn-method + level metadata. */
    public Page<MoveEmbedDto> filterEmbeds(@NotNull Integer pokemonId, @NotNull Pageable pageable) {
        SortRules.requireKnownProperties(pageable, PokemonMove.class);

        // A move is listed once per learn method, so the move id alone doesn't break ties.
        Pageable stable = SortRules.withTiebreakers(pageable,
                List.of(Sort.Order.asc("id.moveId"), Sort.Order.asc("id.learnMethod")));

        return pokemonMoveRepository.findByIdPokemonId(pokemonId, stable)
                .map(pokemonMoveMapper::toEmbedDto);
    }

    @Override
    protected Specification<Move> buildSpecification(@NotNull MoveFilterDto filter) {
        SpecificationBuilder<Move> builder = new SpecificationBuilder<>();

        if (filter.getId() != null) {
            builder.with(FIELD_ID, filter.getId(), SearchOperation.EQUAL);
        }
        if (filter.getIds() != null) {
            builder.with(FIELD_ID, filter.getIds(), SearchOperation.IN);
        }
        if (filter.getName() != null && !filter.getName().isBlank()) {
            builder.with(FIELD_NAME, filter.getName(), SearchOperation.LIKE);
        }
        if (filter.getNameExact() != null && !filter.getNameExact().isBlank()) {
            builder.with(FIELD_NAME, filter.getNameExact(), SearchOperation.EQUAL);
        }
        if (filter.getTypeId() != null) {
            builder.with(FIELD_TYPE_ID, filter.getTypeId(), SearchOperation.EQUAL);
        }
        if (filter.getCategory() != null && !filter.getCategory().isBlank()) {
            builder.with(FIELD_CATEGORY, MoveCategory.fromValue(filter.getCategory()), SearchOperation.EQUAL);
        }
        if (filter.getPriority() != null) {
            builder.with(FIELD_PRIORITY, filter.getPriority(), SearchOperation.EQUAL);
        }
        if (filter.getMinPower() != null) {
            builder.with(FIELD_POWER, filter.getMinPower(), SearchOperation.GREATER_THAN_OR_EQUAL);
        }
        if (filter.getMaxPower() != null) {
            builder.with(FIELD_POWER, filter.getMaxPower(), SearchOperation.LESS_THAN_OR_EQUAL);
        }
        if (filter.getMinAccuracy() != null) {
            builder.with(FIELD_ACCURACY, filter.getMinAccuracy(), SearchOperation.GREATER_THAN_OR_EQUAL);
        }
        if (filter.getMaxAccuracy() != null) {
            builder.with(FIELD_ACCURACY, filter.getMaxAccuracy(), SearchOperation.LESS_THAN_OR_EQUAL);
        }

        Specification<Move> spec = builder.build();

        if (filter.getPokemonId() != null) {
            Integer pokemonId = filter.getPokemonId();
            Specification<Move> pokemonSpec = (root, query, cb) -> {
                Subquery<Integer> subquery = query.subquery(Integer.class);
                Root<PokemonMove> pmRoot = subquery.from(PokemonMove.class);
                subquery.select(pmRoot.get("id").get("moveId"))
                        .where(cb.equal(pmRoot.get("id").get("pokemonId"), pokemonId));
                return root.get("id").in(subquery);
            };
            spec = spec.and(pokemonSpec);
        }

        if (filter.getGame() != null) {
            spec = spec.and(GameSpecifications.movesIn(filter.getGame()));
        }

        return spec;
    }
}
