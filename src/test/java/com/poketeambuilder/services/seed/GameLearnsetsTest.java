package com.poketeambuilder.services.seed;

import java.util.List;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.dtos.pokeapi.common.PokeApiResource;
import com.poketeambuilder.dtos.pokeapi.move.PokemonMoveApiDto;
import com.poketeambuilder.dtos.pokeapi.move.VersionGroupDetail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

class GameLearnsetsTest {

    @Test
    @DisplayName("Scarlet/Violet and its DLCs count for SV; 'champions' counts for Champions; older games for neither")
    void versionGroupsMapToGames() {
        assertThat(GameLearnsets.gamesOf(move("sword-shield"))).isEmpty();
        assertThat(GameLearnsets.gamesOf(move("the-teal-mask"))).containsExactly(Game.SV);
        assertThat(GameLearnsets.gamesOf(move("champions"))).containsExactly(Game.CHAMPIONS);
        assertThat(GameLearnsets.gamesOf(move("scarlet-violet", "champions", "sun-moon")))
                .containsExactlyInAnyOrder(Game.SV, Game.CHAMPIONS);
    }

    @Test
    @DisplayName("A move with no version groups belongs to no game")
    void noDetails() {
        assertThat(GameLearnsets.gamesOf(new PokemonMoveApiDto(resource("tackle"), null))).isEmpty();
    }

    private static PokemonMoveApiDto move(String... groups) {
        List<VersionGroupDetail> details = java.util.Arrays.stream(groups)
                .map(g -> new VersionGroupDetail(1, 0, resource(g), resource("level-up")))
                .toList();
        return new PokemonMoveApiDto(resource("tackle"), details);
    }

    private static PokeApiResource resource(String name) {
        return new PokeApiResource(name, "https://pokeapi.co/api/v2/x/1/");
    }
}
