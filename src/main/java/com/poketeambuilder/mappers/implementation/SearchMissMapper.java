package com.poketeambuilder.mappers.implementation;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.poketeambuilder.entities.SearchMiss;

import com.poketeambuilder.dtos.front.admin.stats.MissedSearchDto;

import com.poketeambuilder.mappers.common.ReadMapper;
import com.poketeambuilder.mappers.common.MapperConfiguration;

/** Maps {@link SearchMiss} rows to the admin usage stats entry. */
@Mapper(config = MapperConfiguration.class)
public interface SearchMissMapper extends ReadMapper<SearchMiss, MissedSearchDto> {

    @Override
    @Mapping(target = "resource", source = "id.resource")
    @Mapping(target = "term", source = "id.term")
    @Mapping(target = "count", source = "missCount")
    MissedSearchDto toReadDto(SearchMiss entity);
}
