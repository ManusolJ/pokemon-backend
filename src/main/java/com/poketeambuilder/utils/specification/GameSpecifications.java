package com.poketeambuilder.utils.specification;

import com.poketeambuilder.entities.Move;
import com.poketeambuilder.entities.Pokemon;
import com.poketeambuilder.entities.SpeciesGame;
import com.poketeambuilder.entities.GameLearnset;
import com.poketeambuilder.entities.PokemonSpecies;

import com.poketeambuilder.utils.enums.Game;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;

/** "Available in a game" filters, backed by {@code species_game} and {@code game_learnset}. */
public final class GameSpecifications {

    private static final String ID = "id";
    private static final String GAME = "game";

    private GameSpecifications() {}

    /** Species available in {@code game}. */
    public static Specification<PokemonSpecies> speciesIn(Game game) {
        return (root, query, cb) -> speciesAvailable(root.get(ID), game, query, cb);
    }

    /** Forms whose species is available in {@code game}. */
    public static Specification<Pokemon> pokemonIn(Game game) {
        return (root, query, cb) -> speciesAvailable(root.get("species").get(ID), game, query, cb);
    }

    /** Moves at least one form can learn in {@code game}. */
    public static Specification<Move> movesIn(Game game) {
        return (root, query, cb) -> {
            Subquery<Integer> sub = query.subquery(Integer.class);
            Root<GameLearnset> learnset = sub.from(GameLearnset.class);
            sub.select(learnset.get(ID).get("moveId"))
                    .where(cb.equal(learnset.get(ID).get(GAME), game),
                           cb.equal(learnset.get(ID).get("moveId"), root.get(ID)));
            return cb.exists(sub);
        };
    }

    private static Predicate speciesAvailable(Path<Integer> speciesId, Game game, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<Integer> sub = query.subquery(Integer.class);
        Root<SpeciesGame> available = sub.from(SpeciesGame.class);
        sub.select(available.get(ID).get("speciesId"))
                .where(cb.equal(available.get(ID).get(GAME), game),
                       cb.equal(available.get(ID).get("speciesId"), speciesId));
        return cb.exists(sub);
    }
}
