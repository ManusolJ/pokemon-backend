package com.poketeambuilder.services.seed;

import java.util.Set;
import java.util.List;
import java.util.EnumSet;
import java.util.Collection;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.dtos.pokeapi.move.PokemonMoveApiDto;
import com.poketeambuilder.dtos.pokeapi.move.VersionGroupDetail;

/**
 * Which games a learnset entry from PokeAPI belongs to. PokeAPI lists every game a move can be
 * learned in as a "version group"; only the ones below count for a game's learnset.
 */
public final class GameLearnsets {

    static final Set<String> SV_VERSION_GROUPS = Set.of("scarlet-violet", "the-teal-mask", "the-indigo-disk");
    static final String CHAMPIONS_VERSION_GROUP = "champions";

    /** One row of {@code game_learnset}. */
    public record Row(Game game, int pokemonId, int moveId) {}

    private GameLearnsets() {}

    /** The games in which a Pokemon learns this move, from the version groups PokeAPI lists. */
    public static Set<Game> gamesOf(PokemonMoveApiDto moveDto) {
        Set<Game> games = EnumSet.noneOf(Game.class);
        List<VersionGroupDetail> details = moveDto.versionGroupDetails();
        if (details == null) {
            return games;
        }
        for (VersionGroupDetail detail : details) {
            String group = detail.versionGroup() == null ? null : detail.versionGroup().name();
            if (group == null) {
                continue;
            }
            if (SV_VERSION_GROUPS.contains(group)) {
                games.add(Game.SV);
            } else if (CHAMPIONS_VERSION_GROUP.equals(group)) {
                games.add(Game.CHAMPIONS);
            }
        }
        return games;
    }

    /** Rows for one Pokemon and one move, one per game it is learned in. */
    public static void addRows(Collection<Row> into, int pokemonId, int moveId, Set<Game> games) {
        for (Game game : games) {
            into.add(new Row(game, pokemonId, moveId));
        }
    }
}
