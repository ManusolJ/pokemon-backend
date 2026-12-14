package com.poketeambuilder.dtos.front.move;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.interfaces.FilterDtoInterface;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;

/**
 * Filter payload for move listings.
 */
@Getter
public class MoveFilterDto implements FilterDtoInterface {

    private Integer id;

    /** Batch lookup: only these moves. At most one page (100) at a time; an empty list matches nothing. */
    @Size(max = 100, message = "At most 100 ids per request")
    private List<@NotNull Integer> ids;

    private Integer pokemonId;

    private String name;

    private String nameExact;

    private Integer typeId;

    /**
     * Matched case-insensitively against {@link com.poketeambuilder.utils.enums.MoveCategory}.
     */
    @Pattern(regexp = "physical|special|status", flags = Pattern.Flag.CASE_INSENSITIVE,
             message = "Category must be one of physical, special, status")
    private String category;

    private Integer priority;

    private Integer minPower;

    private Integer maxPower;

    private Integer minAccuracy;

    private Integer maxAccuracy;

    /** Only entries available in this game: species in its Pokedex, moves in its learnsets. */
    private Game game;
}
