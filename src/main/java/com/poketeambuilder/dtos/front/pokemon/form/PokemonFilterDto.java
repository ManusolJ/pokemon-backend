package com.poketeambuilder.dtos.front.pokemon.form;

import com.poketeambuilder.utils.enums.Game;

import java.util.List;

import com.poketeambuilder.interfaces.FilterDtoInterface;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;

/**
 * Filter payload for Pokemon listings.
 */
@Getter
public class PokemonFilterDto implements FilterDtoInterface {

    private Integer id;

    /** Batch lookup: only these forms. At most one page (100) at a time; an empty list matches nothing. */
    @Size(max = 100, message = "At most 100 ids per request")
    private List<@NotNull Integer> ids;

    private String name;
    private String nameExact;

    private Integer primaryTypeId;
    private Integer secondaryTypeId;

    private List<Integer> typeIds;

    private Integer minHeight;
    private Integer maxHeight;

    private Integer minWeight;
    private Integer maxWeight;

    private Integer minBaseHp;
    private Integer maxBaseHp;
    private Integer minBaseAtk;
    private Integer maxBaseAtk;
    private Integer minBaseDef;
    private Integer maxBaseDef;
    private Integer minBaseSpAtk;
    private Integer maxBaseSpAtk;
    private Integer minBaseSpDef;
    private Integer maxBaseSpDef;
    private Integer minBaseSpeed;
    private Integer maxBaseSpeed;

    private Boolean isDefaultForm;

    private Integer generation;
    private Integer nationalDexNumber;

    private Boolean isBaby;
    private Boolean isMythical;
    private Boolean isLegendary;

    private Boolean isGenderless;
    private Integer minGenderRate;
    private Integer maxGenderRate;

    private Integer minBaseHappiness;
    private Integer maxBaseHappiness;

    private String growthRate;
    private List<String> eggGroups;

    private Boolean hasPreviousEvolution;

    private Boolean evolvesWithItem;
    private Boolean evolvesWithLevelUp;
    private Boolean evolvesWithHappiness;

    private String evolutionItem;
    private String evolutionTrigger;
    private String evolutionTimeOfDay;

    private Integer minEvolutionLevel;
    private Integer maxEvolutionLevel;

    /** Only entries available in this game: species in its Pokedex, moves in its learnsets. */
    private Game game;
}
