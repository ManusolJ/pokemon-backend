package com.poketeambuilder.services.query;

import java.util.List;
import java.util.Comparator;

import com.poketeambuilder.entities.GameFormat;

import com.poketeambuilder.utils.enums.FormatStatus;

import com.poketeambuilder.dtos.front.format.GameFormatReadDto;

import com.poketeambuilder.mappers.implementation.GameFormatMapper;

import com.poketeambuilder.repositories.GameFormatRepository;

import com.poketeambuilder.infrastructure.exceptions.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.constraints.NotNull;

import lombok.RequiredArgsConstructor;

/** Reads formats. There are only a handful, so the list is returned whole, not paged. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GameFormatQueryService {

    /** Current formats first, then upcoming, then outdated; newest start date first within each. */
    private static final Comparator<GameFormatReadDto> ORDER = Comparator
            .comparingInt((GameFormatReadDto dto) -> switch (dto.status()) {
                case CURRENT -> 0;
                case UPCOMING -> 1;
                case OUTDATED -> 2;
            })
            .thenComparing(GameFormatReadDto::startsOn, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(GameFormatReadDto::name);

    private final GameFormatMapper gameFormatMapper;
    private final GameFormatRepository gameFormatRepository;

    /** Current and upcoming formats, plus outdated ones when {@code includeOutdated} is set. */
    public List<GameFormatReadDto> findAll(boolean includeOutdated) {
        return gameFormatRepository.findAll().stream()
                .map(gameFormatMapper::toReadDto)
                .filter(dto -> includeOutdated || dto.status() != FormatStatus.OUTDATED)
                .sorted(ORDER)
                .toList();
    }

    public GameFormatReadDto findById(@NotNull Integer id) {
        return gameFormatMapper.toReadDto(findEntityOrThrow(id));
    }

    GameFormat findEntityOrThrow(Integer id) {
        return gameFormatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Format not found with id: " + id));
    }
}
