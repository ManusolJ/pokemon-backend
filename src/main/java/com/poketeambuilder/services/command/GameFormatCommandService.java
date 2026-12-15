package com.poketeambuilder.services.command;

import com.poketeambuilder.entities.GameFormat;

import com.poketeambuilder.utils.enums.AuditAction;

import com.poketeambuilder.dtos.front.format.GameFormatWriteDto;

import com.poketeambuilder.mappers.implementation.GameFormatMapper;

import com.poketeambuilder.repositories.TeamRepository;
import com.poketeambuilder.repositories.GameFormatRepository;

import com.poketeambuilder.infrastructure.exceptions.InvalidInputException;
import com.poketeambuilder.infrastructure.exceptions.InvalidOperationException;
import com.poketeambuilder.infrastructure.exceptions.ResourceNotFoundException;
import com.poketeambuilder.infrastructure.exceptions.ResourceAlreadyExistsException;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import lombok.RequiredArgsConstructor;

/**
 * Admin changes to formats: create, edit and copy. There is no delete: teams keep pointing at
 * their format for good, and an ended format is simply shown as outdated.
 */
@Service
@Validated
@RequiredArgsConstructor
public class GameFormatCommandService {

    private static final String ENTITY_NAME = "GameFormat";
    private static final String COPY_SUFFIX = " (copy)";
    private static final int MAX_NAME_LENGTH = 80;

    private final GameFormatMapper gameFormatMapper;
    private final TeamRepository teamRepository;
    private final GameFormatRepository gameFormatRepository;
    private final AuditLogCommandService auditLogCommandService;

    @Transactional
    public Integer create(@NotNull Long actorId, @NotNull String actorName, @Valid @NotNull GameFormatWriteDto dto) {
        String name = dto.getName().trim();
        if (gameFormatRepository.existsByNameIgnoreCase(name)) {
            throw new ResourceAlreadyExistsException("A format named '" + name + "' already exists");
        }

        GameFormat format = gameFormatMapper.toEntity(dto);
        format.setName(name);
        GameFormat saved = gameFormatRepository.save(format);

        auditLogCommandService.log(actorId, actorName, AuditAction.ADMIN_FORMAT_CREATE, ENTITY_NAME, saved.getId().toString(), name);
        return saved.getId();
    }

    @Transactional
    public Integer update(@NotNull Long actorId, @NotNull String actorName, @NotNull Integer id, @Valid @NotNull GameFormatWriteDto dto) {
        GameFormat format = findOrThrow(id);
        String name = dto.getName().trim();
        if (gameFormatRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResourceAlreadyExistsException("A format named '" + name + "' already exists");
        }

        if (dto.getGame() != format.getGame() && teamRepository.existsByFormatId(id)) {
            throw new InvalidOperationException("Teams already use this format, so its game can't change: "
                    + "their stats are stored for " + format.getGame().trainingLabel()
                    + ". Create a new format for the other game instead.");
        }

        gameFormatMapper.updateEntity(dto, format);
        format.setName(name);
        gameFormatRepository.save(format);

        auditLogCommandService.log(actorId, actorName, AuditAction.ADMIN_FORMAT_UPDATE, ENTITY_NAME, id.toString(), name);
        return id;
    }

    /**
     * A new format with the same game, battle style and Showdown id, named "… (copy)" and with no
     * dates, ready to be edited into the next regulation.
     */
    @Transactional
    public Integer copy(@NotNull Long actorId, @NotNull String actorName, @NotNull Integer id) {
        GameFormat source = findOrThrow(id);
        String name = freeCopyName(source.getName());

        GameFormat copy = GameFormat.builder()
                .name(name)
                .game(source.getGame())
                .battleStyle(source.getBattleStyle())
                .showdownId(source.getShowdownId())
                .build();
        GameFormat saved = gameFormatRepository.save(copy);

        auditLogCommandService.log(actorId, actorName, AuditAction.ADMIN_FORMAT_CREATE, ENTITY_NAME, saved.getId().toString(),
                name + " (copied from " + source.getName() + ")");
        return saved.getId();
    }

    /** The format for a team, or {@code null} for Free build. An unknown id is a bad request. */
    @Transactional(readOnly = true)
    public GameFormat resolveForTeam(Integer formatId) {
        if (formatId == null) {
            return null;
        }
        return gameFormatRepository.findById(formatId)
                .orElseThrow(() -> new InvalidInputException("Unknown format: " + formatId));
    }

    private GameFormat findOrThrow(Integer id) {
        return gameFormatRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Format not found with id: " + id));
    }

    /** "Reg M-D (copy)", then "Reg M-D (copy 2)" and so on, kept within the name limit. */
    private String freeCopyName(String original) {
        for (int n = 1; ; n++) {
            String suffix = n == 1 ? COPY_SUFFIX : " (copy " + n + ")";
            String base = original.length() + suffix.length() > MAX_NAME_LENGTH
                    ? original.substring(0, MAX_NAME_LENGTH - suffix.length())
                    : original;
            String candidate = base + suffix;
            if (!gameFormatRepository.existsByNameIgnoreCase(candidate)) {
                return candidate;
            }
        }
    }
}
