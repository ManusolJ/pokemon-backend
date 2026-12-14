package com.poketeambuilder.dtos.front.game;

import java.util.List;

/** Every move and ability a game changes. Small enough to send whole. */
public record GameChangesDto(List<GameMoveChangeDto> moves, List<GameAbilityChangeDto> abilities) {}
