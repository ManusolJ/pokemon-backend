package com.poketeambuilder.mappers.implementation;

import java.util.List;

import com.poketeambuilder.entities.Team;

import com.poketeambuilder.dtos.front.team.details.TeamCreateDto;
import com.poketeambuilder.dtos.front.team.details.TeamUpdateDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The strategy write-up on create and update. A blank one is stored as {@code null}, so "has a
 * strategy" means the same thing to every reader. An update that sends an empty one clears it;
 * one that leaves the field out keeps it, like the team's visibility.
 */
class TeamStrategyMappingTest {

    private final TeamMapper mapper = new TeamMapperImpl();

    @Test
    @DisplayName("A create keeps the strategy exactly as written")
    void createKeepsTheText() {
        String text = "## Game plan\n\nLead **Incineroar** + Rillaboom.\n";

        Team team = mapper.toEntity(create(text));

        assertThat(team.getStrategy()).isEqualTo(text);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\n\t\n"})
    @DisplayName("A blank strategy is stored as null")
    void blankBecomesNull(String text) {
        assertThat(mapper.toEntity(create(text)).getStrategy()).isNull();
    }

    @Test
    @DisplayName("An update with an empty strategy clears the one the team had")
    void emptyUpdateClearsTheStrategy() {
        Team team = mapper.toEntity(create("Old plan"));

        mapper.updateEntity(update(""), team);

        assertThat(team.getStrategy()).isNull();
    }

    @Test
    @DisplayName("An update that leaves the strategy out keeps it, so a client that predates it can't wipe it")
    void omittedUpdateKeepsTheStrategy() {
        Team team = mapper.toEntity(create("Old plan"));

        mapper.updateEntity(update(null), team);

        assertThat(team.getStrategy()).isEqualTo("Old plan");
    }

    private TeamUpdateDto update(String strategy) {
        TeamUpdateDto dto = new TeamUpdateDto();
        ReflectionTestUtils.setField(dto, "name", "Kanto");
        ReflectionTestUtils.setField(dto, "strategy", strategy);
        ReflectionTestUtils.setField(dto, "pokemon", List.of());
        return dto;
    }

    private TeamCreateDto create(String strategy) {
        TeamCreateDto dto = new TeamCreateDto();
        ReflectionTestUtils.setField(dto, "name", "Kanto");
        ReflectionTestUtils.setField(dto, "strategy", strategy);
        ReflectionTestUtils.setField(dto, "pokemon", List.of());
        return dto;
    }
}
