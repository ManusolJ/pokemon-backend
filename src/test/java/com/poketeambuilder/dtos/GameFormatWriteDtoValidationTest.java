package com.poketeambuilder.dtos;

import java.util.Set;
import java.time.LocalDate;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.BattleStyle;

import com.poketeambuilder.dtos.front.format.GameFormatWriteDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.ConstraintViolation;

import static org.assertj.core.api.Assertions.assertThat;

class GameFormatWriteDtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void open() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    @Test
    @DisplayName("A complete format is valid")
    void valid() {
        assertThat(validator.validate(format())).isEmpty();
    }

    @Test
    @DisplayName("An end date before the start date is refused")
    void endBeforeStart() {
        GameFormatWriteDto dto = format();
        dto.setEndsOn(dto.getStartsOn().minusDays(1));
        assertThat(paths(validator.validate(dto))).contains("dateOrderValid");
    }

    @Test
    @DisplayName("A Showdown id with capitals or spaces is refused")
    void showdownIdShape() {
        GameFormatWriteDto dto = format();
        dto.setShowdownId("Gen9 VGC");
        assertThat(paths(validator.validate(dto))).contains("showdownId");
    }

    private static GameFormatWriteDto format() {
        GameFormatWriteDto dto = new GameFormatWriteDto();
        dto.setName("Champions Reg M-D Doubles");
        dto.setGame(Game.CHAMPIONS);
        dto.setBattleStyle(BattleStyle.DOUBLES);
        dto.setShowdownId("gen9championsvgc2026regmd");
        dto.setStartsOn(LocalDate.of(2026, 12, 2));
        dto.setEndsOn(LocalDate.of(2027, 3, 3));
        return dto;
    }

    private static Set<String> paths(Set<ConstraintViolation<GameFormatWriteDto>> violations) {
        return violations.stream().map(v -> v.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
    }
}
