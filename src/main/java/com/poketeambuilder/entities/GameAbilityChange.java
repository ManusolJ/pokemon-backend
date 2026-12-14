package com.poketeambuilder.entities;

import com.poketeambuilder.entities.compositeIDs.GameAbilityChangeId;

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

/** An ability that works differently in a game, described in a short sentence. */
@Entity
@Getter
@Setter
@Builder
@Table(name = "game_ability_change")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameAbilityChange {

    @EmbeddedId
    @EqualsAndHashCode.Include
    private GameAbilityChangeId id;

    @Column(name = "short_effect", nullable = false, columnDefinition = "TEXT")
    private String shortEffect;
}
