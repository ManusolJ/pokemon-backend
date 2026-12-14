package com.poketeambuilder.entities;

import com.poketeambuilder.entities.compositeIDs.GameLearnsetId;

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

/** A move a Pokemon form can learn in a game. Written by the PokeAPI import; read by the game filters. */
@Entity
@Getter
@Setter
@Builder
@Table(name = "game_learnset")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameLearnset {

    @EmbeddedId
    @EqualsAndHashCode.Include
    private GameLearnsetId id;

}
