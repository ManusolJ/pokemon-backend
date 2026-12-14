package com.poketeambuilder.entities;

import com.poketeambuilder.entities.compositeIDs.SpeciesGameId;

import jakarta.persistence.Table;
import jakarta.persistence.Entity;
import jakarta.persistence.EmbeddedId;

import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/** A species available in a game. Written by the PokeAPI import; read by the game filters. */
@Entity
@Getter
@Setter
@Builder
@Table(name = "species_game")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SpeciesGame {

    @EmbeddedId
    @EqualsAndHashCode.Include
    private SpeciesGameId id;

}
