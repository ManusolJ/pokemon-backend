package com.poketeambuilder.dtos.front.game;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** An admin's edit of a move's numbers in a game. Leave a field empty for "unchanged". */
@Getter
@Setter
public class GameMoveChangeWriteDto {

    @Min(0) @Max(999)
    private Integer power;

    @Min(1) @Max(100)
    private Integer accuracy;

    @Min(1) @Max(64)
    private Integer pp;

    @Min(1) @Max(100)
    private Integer effectChance;

    @Size(max = 20)
    private String typeName;

    @Size(max = 1000)
    private String shortEffect;
}
