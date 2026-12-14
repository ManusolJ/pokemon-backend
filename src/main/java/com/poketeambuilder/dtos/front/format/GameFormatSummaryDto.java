package com.poketeambuilder.dtos.front.format;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.BattleStyle;
import com.poketeambuilder.utils.enums.FormatStatus;

/** The part of a format shown on a team: enough for its label and the "Outdated" mark. */
public record GameFormatSummaryDto(
    int id,
    String name,
    Game game,
    BattleStyle battleStyle,
    FormatStatus status
) {}
