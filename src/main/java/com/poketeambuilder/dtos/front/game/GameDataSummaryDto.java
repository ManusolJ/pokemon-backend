package com.poketeambuilder.dtos.front.game;

import java.util.List;

/** What the import stored for a game, for the admin Seed page. */
public record GameDataSummaryDto(long species, long learnsetRows, List<String> speciesWithoutMoves) {}
