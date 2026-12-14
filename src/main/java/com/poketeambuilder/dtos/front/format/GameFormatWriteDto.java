package com.poketeambuilder.dtos.front.format;

import java.time.LocalDate;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.BattleStyle;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.AssertTrue;

import lombok.Getter;
import lombok.Setter;

/** Payload for creating or editing a format (admin only). */
@Getter
@Setter
public class GameFormatWriteDto {

    @NotBlank
    @Size(max = 80, message = "Format name must be at most 80 characters long")
    private String name;

    @NotNull(message = "Game is required")
    private Game game;

    @NotNull(message = "Battle style is required")
    private BattleStyle battleStyle;

    /** Showdown's id for the format, such as {@code gen9championsvgc2026regmd}. Optional. */
    @Size(max = 80)
    @Pattern(regexp = "[a-z0-9]*", message = "Showdown ID may only contain lowercase letters and digits")
    private String showdownId;

    private LocalDate startsOn;

    private LocalDate endsOn;

    @AssertTrue(message = "The end date can't be before the start date")
    private boolean isDateOrderValid() {
        return startsOn == null || endsOn == null || !endsOn.isBefore(startsOn);
    }
}
