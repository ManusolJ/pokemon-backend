package com.poketeambuilder.services.query;

import java.util.List;
import java.util.Comparator;

import com.poketeambuilder.utils.enums.Game;

import com.poketeambuilder.entities.GameMoveChange;
import com.poketeambuilder.entities.GameAbilityChange;

import com.poketeambuilder.dtos.front.game.GameChangesDto;
import com.poketeambuilder.dtos.front.game.GameLearnsetDto;
import com.poketeambuilder.dtos.front.game.GameMoveChangeDto;
import com.poketeambuilder.dtos.front.game.GameDataSummaryDto;
import com.poketeambuilder.dtos.front.game.GameAbilityChangeDto;

import com.poketeambuilder.repositories.GameMoveChangeRepository;
import com.poketeambuilder.repositories.GameAbilityChangeRepository;

import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.constraints.NotNull;

import lombok.RequiredArgsConstructor;

/** Reads the data that differs between games: changes, learnsets and what the import stored. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GameDataQueryService {

    private static final String GAME_MOVES = "SELECT move_id FROM game_learnset WHERE game = ? AND pokemon_id = ? ORDER BY move_id";
    private static final String ALL_MOVES = "SELECT DISTINCT move_id FROM pokemon_move WHERE pokemon_id = ? ORDER BY move_id";
    private static final String DEFAULT_FORM = """
            SELECT d.id FROM pokemon p
            JOIN pokemon d ON d.species_id = p.species_id AND d.is_default_form
            WHERE p.id = ? AND d.id <> p.id
            """;

    private final JdbcTemplate jdbcTemplate;
    private final GameMoveChangeRepository gameMoveChangeRepository;
    private final GameAbilityChangeRepository gameAbilityChangeRepository;

    public GameChangesDto findChanges(@NotNull Game game) {
        List<GameMoveChangeDto> moves = gameMoveChangeRepository.findByIdGame(game).stream()
                .map(GameDataQueryService::toDto)
                .sorted(Comparator.comparing(GameMoveChangeDto::moveName))
                .toList();
        List<GameAbilityChangeDto> abilities = gameAbilityChangeRepository.findByIdGame(game).stream()
                .map(GameDataQueryService::toDto)
                .sorted(Comparator.comparing(GameAbilityChangeDto::abilityName))
                .toList();
        return new GameChangesDto(moves, abilities);
    }

    /**
     * The form's learnset in {@code game}. A form without one of its own, such as a Mega, uses its
     * default form's. When the game has neither yet, it falls back to the form's learnset from
     * every game, and says so.
     */
    public GameLearnsetDto findLearnset(@NotNull Game game, @NotNull Integer pokemonId) {
        List<Integer> own = jdbcTemplate.queryForList(GAME_MOVES, Integer.class, game.getValue(), pokemonId);
        if (!own.isEmpty()) {
            return new GameLearnsetDto(own, false);
        }

        List<Integer> defaultForm = jdbcTemplate.queryForList(DEFAULT_FORM, Integer.class, pokemonId);
        for (Integer formId : defaultForm) {
            List<Integer> inherited = jdbcTemplate.queryForList(GAME_MOVES, Integer.class, game.getValue(), formId);
            if (!inherited.isEmpty()) {
                return new GameLearnsetDto(inherited, false);
            }
        }

        List<Integer> fallback = jdbcTemplate.queryForList(ALL_MOVES, Integer.class, pokemonId);
        if (fallback.isEmpty() && !defaultForm.isEmpty()) {
            fallback = jdbcTemplate.queryForList(ALL_MOVES, Integer.class, defaultForm.getFirst());
        }
        return new GameLearnsetDto(fallback, true);
    }

    /** Species and learnset counts for a game, and the species PokeAPI has no moves for yet. */
    public GameDataSummaryDto findSummary(@NotNull Game game) {
        Long species = jdbcTemplate.queryForObject("SELECT count(*) FROM species_game WHERE game = ?", Long.class, game.getValue());
        Long rows = jdbcTemplate.queryForObject("SELECT count(*) FROM game_learnset WHERE game = ?", Long.class, game.getValue());
        List<String> withoutMoves = jdbcTemplate.queryForList("""
                SELECT s.name FROM species_game sg
                JOIN pokemon_species s ON s.id = sg.species_id
                WHERE sg.game = ?
                  AND NOT EXISTS (
                      SELECT 1 FROM game_learnset gl
                      JOIN pokemon p ON p.id = gl.pokemon_id
                      WHERE gl.game = sg.game AND p.species_id = sg.species_id)
                ORDER BY s.name
                """, String.class, game.getValue());
        return new GameDataSummaryDto(species == null ? 0 : species, rows == null ? 0 : rows, withoutMoves);
    }

    static GameMoveChangeDto toDto(GameMoveChange change) {
        return new GameMoveChangeDto(change.getId().getMoveName(), change.getPower(), change.getAccuracy(),
                change.getPp(), change.getEffectChance(), change.getTypeName(), change.getShortEffect());
    }

    static GameAbilityChangeDto toDto(GameAbilityChange change) {
        return new GameAbilityChangeDto(change.getId().getAbilityName(), change.getShortEffect());
    }
}
