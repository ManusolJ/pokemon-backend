package com.poketeambuilder.dtos.front.team.details;

import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * Partial-update payload for PATCH /teams/{id}. Every field is optional and only the ones set on
 * the payload are applied. Updating the team's roster requires a full {@link TeamUpdateDto}.
 */
@Getter
@Setter
public class TeamPatchDto {

    @Size(max = 50, message = "Team name must be at most 50 characters long")
    private String name;

    private Boolean isPublic;

    /**
     * The {@code version} the client last read. A stale value is refused with 409. Optional only so
     * clients deployed before optimistic locking keep working; make it required once they're gone.
     */
    private Long version;
}
