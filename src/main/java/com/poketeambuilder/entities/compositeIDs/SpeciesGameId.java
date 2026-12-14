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

/** Composite identifier for {@link com.poketeambuilder.entities.SpeciesGame}. */
@Getter
@Setter
@Embeddable
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class SpeciesGameId implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Column(name = "species_id", nullable = false)
    private Integer speciesId;

    @Column(name = "game", nullable = false, length = 16)
    private Game game;
}
