package com.poketeambuilder.entities;

import com.poketeambuilder.entities.compositeIDs.GameMoveChangeId;

import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EmbeddedId;

import lombok.Getter;
import lombok.Setter;
import lombok.Builder;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/** A move whose numbers differ in a game. A {@code null} field means "same as the base data". */
@Entity
@Getter
@Setter
@Builder
@Table(name = "game_move_change")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameMoveChange {

    @EmbeddedId
    @EqualsAndHashCode.Include
    private GameMoveChangeId id;

    @Column(name = "power")
    private Integer power;

    @Column(name = "accuracy")
    private Integer accuracy;

    @Column(name = "pp")
    private Integer pp;

    @Column(name = "effect_chance")
    private Integer effectChance;

    @Column(name = "type_name", length = 20)
    private String typeName;

    @Column(name = "short_effect", columnDefinition = "TEXT")
    private String shortEffect;
}
