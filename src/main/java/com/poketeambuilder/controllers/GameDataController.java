package com.poketeambuilder.controllers;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.dtos.front.game.GameChangesDto;
import com.poketeambuilder.dtos.front.game.GameLearnsetDto;
import com.poketeambuilder.dtos.front.game.GameDataSummaryDto;
import com.poketeambuilder.dtos.front.game.GameMoveChangeWriteDto;
import com.poketeambuilder.dtos.front.game.GameAbilityChangeWriteDto;

import com.poketeambuilder.services.query.GameDataQueryService;
import com.poketeambuilder.services.command.GameDataCommandService;

import com.poketeambuilder.infrastructure.security.AuthenticatedUser;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/** Data that differs between games: public reads, admin-only edits. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class GameDataController {

    private final GameDataQueryService gameDataQueryService;
    private final GameDataCommandService gameDataCommandService;

    /** Every move and ability the game changes. */
    @GetMapping("/games/{game}/changes")
    public ResponseEntity<GameChangesDto> getChanges(@PathVariable Game game) {
        return ResponseEntity.ok(gameDataQueryService.findChanges(game));
    }

    /** The moves a form can learn in the game. */
    @GetMapping("/games/{game}/learnsets/{pokemonId}")
    public ResponseEntity<GameLearnsetDto> getLearnset(@PathVariable Game game, @PathVariable Integer pokemonId) {
        return ResponseEntity.ok(gameDataQueryService.findLearnset(game, pokemonId));
    }

    @GetMapping("/admin/games/{game}/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GameDataSummaryDto> getSummary(@PathVariable Game game) {
        return ResponseEntity.ok(gameDataQueryService.findSummary(game));
    }

    @PutMapping("/admin/games/{game}/move-changes/{moveName}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> saveMoveChange(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Game game,
                                               @PathVariable String moveName, @Valid @RequestBody GameMoveChangeWriteDto dto) {
        gameDataCommandService.saveMoveChange(user.getId(), user.getUsername(), game, moveName, dto);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/admin/games/{game}/move-changes/{moveName}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMoveChange(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Game game, @PathVariable String moveName) {
        gameDataCommandService.deleteMoveChange(user.getId(), user.getUsername(), game, moveName);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/admin/games/{game}/ability-changes/{abilityName}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> saveAbilityChange(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Game game,
                                                  @PathVariable String abilityName, @Valid @RequestBody GameAbilityChangeWriteDto dto) {
        gameDataCommandService.saveAbilityChange(user.getId(), user.getUsername(), game, abilityName, dto);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/admin/games/{game}/ability-changes/{abilityName}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteAbilityChange(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Game game, @PathVariable String abilityName) {
        gameDataCommandService.deleteAbilityChange(user.getId(), user.getUsername(), game, abilityName);
        return ResponseEntity.noContent().build();
    }
}
