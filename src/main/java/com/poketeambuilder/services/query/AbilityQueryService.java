package com.poketeambuilder.services.query;

import com.poketeambuilder.entities.Ability;

import com.poketeambuilder.dtos.front.ability.AbilityReadDto;
import com.poketeambuilder.dtos.front.ability.AbilityFilterDto;
import com.poketeambuilder.dtos.front.ability.AbilitySummaryDto;

import com.poketeambuilder.mappers.common.ReadMapper;
import com.poketeambuilder.mappers.implementation.AbilityMapper;

import com.poketeambuilder.repositories.BaseRepository;
import com.poketeambuilder.repositories.AbilityRepository;

import com.poketeambuilder.utils.enums.SearchOperation;
import com.poketeambuilder.utils.specification.SpecificationBuilder;

import com.poketeambuilder.services.command.SearchMissCommandService;

import org.springframework.stereotype.Service;

import org.springframework.cache.CacheManager;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Read access to {@link Ability} reference data. */
@Service
@Validated
public class AbilityQueryService extends AbstractQueryService<Ability, Integer, AbilityFilterDto, AbilityReadDto> {

    private static final String FIELD_ID = "id";
    private static final String FIELD_NAME = "name";

    private final AbilityMapper abilityMapper;
    private final AbilityRepository abilityRepository;
    private final SearchMissCommandService searchMissCommandService;

    public AbilityQueryService(CacheManager cacheManager, AbilityMapper abilityMapper, AbilityRepository abilityRepository, SearchMissCommandService searchMissCommandService) {
        super(cacheManager);
        this.abilityMapper = abilityMapper;
        this.abilityRepository = abilityRepository;
        this.searchMissCommandService = searchMissCommandService;
    }

    @Override
    protected void onMissedSearch(String term) {
        searchMissCommandService.record(getEntityName(), term);
    }

    @Override
    protected String getEntityName() {
        return "Ability";
    }

    @Override
    protected String getCacheName() {
        return "abilities";
    }

    @Override
    protected ReadMapper<Ability, AbilityReadDto> getMapper() {
        return abilityMapper;
    }

    @Override
    protected BaseRepository<Ability, Integer> getRepository() {
        return abilityRepository;
    }

    /** Compact projection for embed / picker use cases. */
    public Page<AbilitySummaryDto> filterAbilitySummaries(@Valid @NotNull AbilityFilterDto filter, @NotNull Pageable pageable) {
        return filterAndMap(filter, pageable, abilityMapper::toSummaryDto);
    }

    @Override
    protected Specification<Ability> buildSpecification(@NotNull AbilityFilterDto filter) {
        SpecificationBuilder<Ability> builder = new SpecificationBuilder<>();

        if (filter.getId() != null) {
            builder.with(FIELD_ID, filter.getId(), SearchOperation.EQUAL);
        }

        if (filter.getName() != null && !filter.getName().isBlank()) {
            builder.with(FIELD_NAME, filter.getName(), SearchOperation.LIKE);
        }

        if (filter.getNameExact() != null && !filter.getNameExact().isBlank()) {
            builder.with(FIELD_NAME, filter.getNameExact(), SearchOperation.EQUAL);
        }

        return builder.build();
    }
}
