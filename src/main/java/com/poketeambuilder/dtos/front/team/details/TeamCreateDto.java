package com.poketeambuilder.dtos.front.team.details;

import com.poketeambuilder.dtos.front.team.roster.TeamPokemonCreateDto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;

/** Payload for team creation. A team must have between 1 and 6 Pokemon and a non-blank name. */
@Getter
public class TeamCreateDto {

    @NotBlank
    @Size(max = 50, message = "Team name must be at most 50 characters long")
    private String name;

    private Boolean isPublic;

    /** The team's format; {@code null} is a Free build. */
    private Integer formatId;

    @Size(max = 10000, message = "Team strategy must be at most 10000 characters long")
    private String strategy;

    @Valid
    @NotNull
    @Size(min = 1, max = 6, message = "A team must have between 1 and 6 Pokemon")
    private List<TeamPokemonCreateDto> pokemon;
}
