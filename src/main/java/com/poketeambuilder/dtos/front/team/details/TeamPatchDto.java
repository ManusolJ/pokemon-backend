package com.poketeambuilder.dtos.front.team.details;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import lombok.Getter;
import lombok.Setter;

/**
 * Partial-update payload for PATCH /teams/{id}. Only the fields set on the payload are applied;
 * {@code version} is always required. Updating the team's roster requires a full
 * {@link TeamUpdateDto}.
 */
@Getter
@Setter
public class TeamPatchDto {

    /**
     * Left out to keep the current name. A name that is sent must not be blank: one used to be
     * dropped silently, so the client saw a success and nothing changed. {@code (?s)} lets a name
     * span lines; {@code null} passes, as with every {@code @Pattern}.
     */
    @Size(max = 50, message = "Team name must be at most 50 characters long")
    @Pattern(regexp = "(?s).*\\S.*", message = "Team name must not be blank")
    private String name;

    private Boolean isPublic;

    /**
     * The {@code version} the client last read. A stale one is refused with 409, so an edit made
     * from an outdated copy can't overwrite newer changes.
     */
    @NotNull(message = "Team version is required")
    private Long version;
}
