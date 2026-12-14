package com.poketeambuilder.dtos.front.format;

import java.time.LocalDate;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.BattleStyle;
import com.poketeambuilder.utils.enums.FormatStatus;

/** A format with its status for today. */
public record GameFormatReadDto(
    int id,
    String name,
    Game game,
    BattleStyle battleStyle,
    String showdownId,
    LocalDate startsOn,
    LocalDate endsOn,
    FormatStatus status,
    long version
) {}
