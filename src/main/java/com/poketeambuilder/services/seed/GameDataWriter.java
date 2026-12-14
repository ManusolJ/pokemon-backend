package com.poketeambuilder.services.seed;

import java.util.List;
import java.util.Collection;

import com.poketeambuilder.utils.enums.Game;

import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import lombok.RequiredArgsConstructor;

/**
 * Plain JDBC writes for {@code game_learnset} and {@code species_game}. A full import writes
 * tens of thousands of learnset rows; batched inserts keep that from slowing the seed down the
 * way one entity save per row would. Callers run these inside their own transaction.
 */
@Component
@RequiredArgsConstructor
public class GameDataWriter {

    private static final int BATCH_SIZE = 1000;

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    /** Replaces the game learnsets of the given forms with {@code rows}. */
    public void replaceLearnsets(Collection<Integer> pokemonIds, List<GameLearnsets.Row> rows) {
        if (pokemonIds.isEmpty()) {
            return;
        }
        namedJdbcTemplate.update("DELETE FROM game_learnset WHERE pokemon_id IN (:ids)",
                new MapSqlParameterSource("ids", pokemonIds));
        jdbcTemplate.batchUpdate("INSERT INTO game_learnset (game, pokemon_id, move_id) VALUES (?, ?, ?)",
                rows, BATCH_SIZE, (ps, row) -> {
                    ps.setString(1, row.game().getValue());
                    ps.setInt(2, row.pokemonId());
                    ps.setInt(3, row.moveId());
                });
    }

    /** Replaces the species available in {@code game} with {@code speciesIds}, skipping unknown ids. */
    public int replaceSpecies(Game game, Collection<Integer> speciesIds) {
        jdbcTemplate.update("DELETE FROM species_game WHERE game = ?", game.getValue());
        if (speciesIds.isEmpty()) {
            return 0;
        }
        return namedJdbcTemplate.update("""
                INSERT INTO species_game (species_id, game)
                SELECT s.id, :game FROM pokemon_species s WHERE s.id IN (:ids)
                """, new MapSqlParameterSource("game", game.getValue()).addValue("ids", speciesIds));
    }

    /** Marks as available in {@code game} every species with a form that has a learnset there. */
    public int replaceSpeciesFromLearnsets(Game game) {
        jdbcTemplate.update("DELETE FROM species_game WHERE game = ?", game.getValue());
        return jdbcTemplate.update("""
                INSERT INTO species_game (species_id, game)
                SELECT DISTINCT p.species_id, gl.game FROM game_learnset gl
                JOIN pokemon p ON p.id = gl.pokemon_id
                WHERE gl.game = ?
                """, game.getValue());
    }
}
