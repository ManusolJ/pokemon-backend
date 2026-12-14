package com.poketeambuilder.services.command;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.AuditAction;

import com.poketeambuilder.entities.GameMoveChange;
import com.poketeambuilder.entities.GameAbilityChange;
import com.poketeambuilder.entities.compositeIDs.GameMoveChangeId;
import com.poketeambuilder.entities.compositeIDs.GameAbilityChangeId;

import com.poketeambuilder.dtos.front.game.GameMoveChangeWriteDto;
import com.poketeambuilder.dtos.front.game.GameAbilityChangeWriteDto;

import com.poketeambuilder.repositories.GameMoveChangeRepository;
import com.poketeambuilder.repositories.GameAbilityChangeRepository;

import com.poketeambuilder.infrastructure.exceptions.InvalidInputException;

import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import lombok.RequiredArgsConstructor;

/** Admin edits of the moves and abilities a game changes. */
@Service
@Validated
@RequiredArgsConstructor
public class GameDataCommandService {

    private static final String ENTITY_NAME = "GameData";

    private final JdbcTemplate jdbcTemplate;
    private final AuditLogCommandService auditLogCommandService;
    private final GameMoveChangeRepository gameMoveChangeRepository;
    private final GameAbilityChangeRepository gameAbilityChangeRepository;

    /** Creates or replaces a move's changes. A change with every field empty is removed instead. */
    @Transactional
    public void saveMoveChange(@NotNull Long actorId, @NotNull String actorName, @NotNull Game game,
                               @NotNull String moveName, @Valid @NotNull GameMoveChangeWriteDto dto) {
        requireExists("move", moveName);
        String typeName = blankToNull(dto.getTypeName());
        if (typeName != null) {
            requireExists("type", typeName);
        }

        GameMoveChangeId id = new GameMoveChangeId(game, moveName);
        String shortEffect = blankToNull(dto.getShortEffect());
        if (dto.getPower() == null && dto.getAccuracy() == null && dto.getPp() == null
                && dto.getEffectChance() == null && typeName == null && shortEffect == null) {
            gameMoveChangeRepository.deleteById(id);
        } else {
            gameMoveChangeRepository.save(GameMoveChange.builder()
                    .id(id)
                    .power(dto.getPower())
                    .accuracy(dto.getAccuracy())
                    .pp(dto.getPp())
                    .effectChance(dto.getEffectChance())
                    .typeName(typeName)
                    .shortEffect(shortEffect)
                    .build());
        }
        audit(actorId, actorName, game, "move " + moveName);
    }

    @Transactional
    public void deleteMoveChange(@NotNull Long actorId, @NotNull String actorName, @NotNull Game game, @NotNull String moveName) {
        gameMoveChangeRepository.deleteById(new GameMoveChangeId(game, moveName));
        audit(actorId, actorName, game, "move " + moveName + " (removed)");
    }

    @Transactional
    public void saveAbilityChange(@NotNull Long actorId, @NotNull String actorName, @NotNull Game game,
                                  @NotNull String abilityName, @Valid @NotNull GameAbilityChangeWriteDto dto) {
        requireExists("ability", abilityName);
        gameAbilityChangeRepository.save(GameAbilityChange.builder()
                .id(new GameAbilityChangeId(game, abilityName))
                .shortEffect(dto.getShortEffect().trim())
                .build());
        audit(actorId, actorName, game, "ability " + abilityName);
    }

    @Transactional
    public void deleteAbilityChange(@NotNull Long actorId, @NotNull String actorName, @NotNull Game game, @NotNull String abilityName) {
        gameAbilityChangeRepository.deleteById(new GameAbilityChangeId(game, abilityName));
        audit(actorId, actorName, game, "ability " + abilityName + " (removed)");
    }

    /** {@code table} is one of a fixed set of names, never user input. */
    private void requireExists(String table, String name) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM " + table + " WHERE name = ?)", Boolean.class, name);
        if (!Boolean.TRUE.equals(exists)) {
            throw new InvalidInputException("Unknown " + table + ": " + name);
        }
    }

    private void audit(Long actorId, String actorName, Game game, String what) {
        auditLogCommandService.log(actorId, actorName, AuditAction.ADMIN_GAME_DATA_UPDATE, ENTITY_NAME, game.getValue(), what);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
