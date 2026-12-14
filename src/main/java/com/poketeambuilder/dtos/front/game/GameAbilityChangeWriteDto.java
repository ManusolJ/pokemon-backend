package com.poketeambuilder.dtos.front.game;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.Setter;

/** An admin's description of how an ability works in a game. */
@Getter
@Setter
public class GameAbilityChangeWriteDto {

    @NotBlank
    @Size(max = 1000)
    private String shortEffect;
}
