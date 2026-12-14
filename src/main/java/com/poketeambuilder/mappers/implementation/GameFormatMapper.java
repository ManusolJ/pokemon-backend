package com.poketeambuilder.mappers.implementation;

import java.time.LocalDate;
import java.time.ZoneOffset;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.BeanMapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.poketeambuilder.entities.GameFormat;

import com.poketeambuilder.utils.enums.FormatStatus;

import com.poketeambuilder.dtos.front.format.GameFormatReadDto;
import com.poketeambuilder.dtos.front.format.GameFormatWriteDto;
import com.poketeambuilder.dtos.front.format.GameFormatSummaryDto;

import com.poketeambuilder.mappers.common.ReadMapper;
import com.poketeambuilder.mappers.common.SummaryMapper;
import com.poketeambuilder.mappers.common.MapperConfiguration;

/** Maps {@link GameFormat} to its DTOs. The status is worked out for today, in UTC. */
@Mapper(config = MapperConfiguration.class)
public interface GameFormatMapper extends ReadMapper<GameFormat, GameFormatReadDto>, SummaryMapper<GameFormat, GameFormatSummaryDto> {

    @Override
    @Mapping(target = "status", expression = "java(statusOf(entity))")
    GameFormatReadDto toReadDto(GameFormat entity);

    @Override
    @Mapping(target = "status", expression = "java(statusOf(entity))")
    GameFormatSummaryDto toSummaryDto(GameFormat entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "game", source = "game")
    @Mapping(target = "battleStyle", source = "battleStyle")
    @Mapping(target = "showdownId", source = "showdownId")
    @Mapping(target = "startsOn", source = "startsOn")
    @Mapping(target = "endsOn", source = "endsOn")
    GameFormat toEntity(GameFormatWriteDto dto);

    /** A full replacement: a field left empty in the form is cleared, not kept. */
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "game", source = "game")
    @Mapping(target = "battleStyle", source = "battleStyle")
    @Mapping(target = "showdownId", source = "showdownId")
    @Mapping(target = "startsOn", source = "startsOn")
    @Mapping(target = "endsOn", source = "endsOn")
    void updateEntity(GameFormatWriteDto dto, @MappingTarget GameFormat entity);

    default FormatStatus statusOf(GameFormat entity) {
        return FormatStatus.of(entity.getStartsOn(), entity.getEndsOn(), LocalDate.now(ZoneOffset.UTC));
    }
}
