package com.poketeambuilder.dtos.front.game;

import java.util.List;

/**
 * The moves a form can learn in a game. {@code fallback} is true when PokeAPI has no learnset
 * for it in that game yet, and the list is its learnset from every game instead.
 */
public record GameLearnsetDto(List<Integer> moveIds, boolean fallback) {}
