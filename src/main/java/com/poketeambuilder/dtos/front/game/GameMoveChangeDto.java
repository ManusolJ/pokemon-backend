package com.poketeambuilder.dtos.front.game;

/** How a move differs in a game. A {@code null} field is unchanged. */
public record GameMoveChangeDto(
    String moveName,
    Integer power,
    Integer accuracy,
    Integer pp,
    Integer effectChance,
    String typeName,
    String shortEffect
) {}
