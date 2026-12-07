package com.poketeambuilder.services.query;

import com.poketeambuilder.entities.Item;

import com.poketeambuilder.dtos.front.item.ItemReadDto;
import com.poketeambuilder.dtos.front.item.ItemFilterDto;
import com.poketeambuilder.dtos.front.item.ItemSummaryDto;

import com.poketeambuilder.mappers.common.ReadMapper;
import com.poketeambuilder.mappers.implementation.ItemMapper;

import com.poketeambuilder.repositories.BaseRepository;
import com.poketeambuilder.repositories.ItemRepository;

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

/** Read access to {@link Item} reference data. */
@Service
@Validated
public class ItemQueryService extends AbstractQueryService<Item, Integer, ItemFilterDto, ItemReadDto> {

    private static final String FIELD_ID = "id";
    private static final String FIELD_NAME = "name";

    private final ItemMapper itemMapper;
    private final ItemRepository itemRepository;
    private final SearchMissCommandService searchMissCommandService;

    public ItemQueryService(CacheManager cacheManager, ItemMapper itemMapper, ItemRepository itemRepository, SearchMissCommandService searchMissCommandService) {
        super(cacheManager);
        this.itemMapper = itemMapper;
        this.itemRepository = itemRepository;
        this.searchMissCommandService = searchMissCommandService;
    }

    @Override
    protected void onMissedSearch(String term) {
        searchMissCommandService.record(getEntityName(), term);
    }

    @Override
    protected String getEntityName() {
        return "Item";
    }

    @Override
    protected String getCacheName() {
        return "items";
    }

    @Override
    protected ReadMapper<Item, ItemReadDto> getMapper() {
        return itemMapper;
    }

    @Override
    protected BaseRepository<Item, Integer> getRepository() {
        return itemRepository;
    }

    /** Compact projection for embed / picker use cases. */
    public Page<ItemSummaryDto> filterItemSummaries(@Valid @NotNull ItemFilterDto filter, @NotNull Pageable pageable) {
        return filterAndMap(filter, pageable, itemMapper::toSummaryDto);
    }

    @Override
    protected Specification<Item> buildSpecification(@NotNull ItemFilterDto filter) {
        SpecificationBuilder<Item> builder = new SpecificationBuilder<>();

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
