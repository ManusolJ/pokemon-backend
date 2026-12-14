package com.poketeambuilder.dtos.front.team.details;

import com.poketeambuilder.dtos.front.team.roster.TeamPokemonCreateDto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;

import lombok.Getter;

/** Full-replacement payload for PUT /teams/{id}. */
@Getter
public class TeamUpdateDto {

    @NotBlank
    @Size(max = 50, message = "Team name must be at most 50 characters long")
    private String name;

    private Boolean isPublic;

    /** The team's format; {@code null} is a Free build. */
    private Integer formatId;

    /** Left out to keep the current strategy; an empty one clears it. */
    @Size(max = 10000, message = "Team strategy must be at most 10000 characters long")
    private String strategy;

    @Valid
    @NotNull
    @Size(min = 1, max = 6, message = "A team must have between 1 and 6 Pokemon")
    private List<TeamPokemonCreateDto> pokemon;

    /** The {@code version} the client last read; see {@link TeamPatchDto#getVersion()}. */
    @NotNull(message = "Team version is required")
    private Long version;
}
