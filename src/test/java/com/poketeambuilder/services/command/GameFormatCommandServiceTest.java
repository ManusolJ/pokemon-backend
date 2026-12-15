package com.poketeambuilder.services.command;

import com.poketeambuilder.entities.GameFormat;

import com.poketeambuilder.utils.enums.Game;
import com.poketeambuilder.utils.enums.BattleStyle;

import com.poketeambuilder.mappers.implementation.GameFormatMapper;

import com.poketeambuilder.repositories.TeamRepository;
import com.poketeambuilder.repositories.GameFormatRepository;

import com.poketeambuilder.dtos.front.format.GameFormatWriteDto;

import com.poketeambuilder.infrastructure.exceptions.InvalidInputException;
import com.poketeambuilder.infrastructure.exceptions.InvalidOperationException;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class GameFormatCommandServiceTest {

    @Mock private GameFormatMapper gameFormatMapper;
    @Mock private TeamRepository teamRepository;
    @Mock private GameFormatRepository gameFormatRepository;
    @Mock private AuditLogCommandService auditLogCommandService;

    @InjectMocks private GameFormatCommandService service;

    @Test
    @DisplayName("A copy keeps the game, style and Showdown id, drops the dates and gets a free name")
    void copyKeepsTheRulesAndFindsAFreeName() {
        GameFormat source = GameFormat.builder()
                .name("Reg M-D")
                .game(Game.CHAMPIONS)
                .battleStyle(BattleStyle.DOUBLES)
                .showdownId("gen9championsvgc2026regmd")
                .startsOn(LocalDate.of(2026, 12, 2))
                .endsOn(LocalDate.of(2027, 3, 3))
                .build();
        when(gameFormatRepository.findById(1)).thenReturn(Optional.of(source));
        when(gameFormatRepository.existsByNameIgnoreCase("Reg M-D (copy)")).thenReturn(true);
        when(gameFormatRepository.existsByNameIgnoreCase("Reg M-D (copy 2)")).thenReturn(false);
        when(gameFormatRepository.save(any(GameFormat.class))).thenAnswer(call -> {
            GameFormat saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 2);
            return saved;
        });

        service.copy(9L, "admin", 1);

        ArgumentCaptor<GameFormat> captor = ArgumentCaptor.forClass(GameFormat.class);
        verify(gameFormatRepository).save(captor.capture());
        GameFormat copy = captor.getValue();
        assertThat(copy.getName()).isEqualTo("Reg M-D (copy 2)");
        assertThat(copy.getGame()).isEqualTo(Game.CHAMPIONS);
        assertThat(copy.getBattleStyle()).isEqualTo(BattleStyle.DOUBLES);
        assertThat(copy.getShowdownId()).isEqualTo("gen9championsvgc2026regmd");
        assertThat(copy.getStartsOn()).isNull();
        assertThat(copy.getEndsOn()).isNull();
    }

    @Test
    @DisplayName("No format id is a Free build; an unknown one is a bad request")
    void resolvingATeamsFormat() {
        when(gameFormatRepository.findById(404)).thenReturn(Optional.empty());

        assertThat(service.resolveForTeam(null)).isNull();
        assertThatThrownBy(() -> service.resolveForTeam(404)).isInstanceOf(InvalidInputException.class);
    }

    @Test
    @DisplayName("A format teams use can't switch to another game; its name and dates still can change")
    void gameIsFixedOnceTeamsUseTheFormat() {
        GameFormat used = GameFormat.builder().name("Reg M-D").game(Game.CHAMPIONS).battleStyle(BattleStyle.DOUBLES).build();
        when(gameFormatRepository.findById(1)).thenReturn(Optional.of(used));
        when(teamRepository.existsByFormatId(1)).thenReturn(true);

        assertThatThrownBy(() -> service.update(9L, "admin", 1, write("Reg M-D", Game.SV)))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("Stat Points");

        service.update(9L, "admin", 1, write("Reg M-D (renamed)", Game.CHAMPIONS));
        verify(gameFormatMapper).updateEntity(any(GameFormatWriteDto.class), any(GameFormat.class));
    }

    private static GameFormatWriteDto write(String name, Game game) {
        GameFormatWriteDto dto = new GameFormatWriteDto();
        dto.setName(name);
        dto.setGame(game);
        dto.setBattleStyle(BattleStyle.DOUBLES);
        return dto;
    }
}
