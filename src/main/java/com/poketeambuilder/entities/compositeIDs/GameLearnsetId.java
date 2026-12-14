package com.poketeambuilder.entities.compositeIDs;

import java.io.Serial;
import java.io.Serializable;

import com.poketeambuilder.utils.enums.Game;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/** Composite identifier for {@link com.poketeambuilder.entities.GameLearnset}. */
@Getter
@Setter
@Embeddable
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class GameLearnsetId implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Column(name = "game", nullable = false, length = 16)
    private Game game;

    @Column(name = "pokemon_id", nullable = false)
    private Integer pokemonId;

    @Column(name = "move_id", nullable = false)
    private Integer moveId;
}
