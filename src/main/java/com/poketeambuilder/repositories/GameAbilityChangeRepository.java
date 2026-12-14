package com.poketeambuilder.repositories;

import java.util.List;

import com.poketeambuilder.entities.GameAbilityChange;
import com.poketeambuilder.entities.compositeIDs.GameAbilityChangeId;

import com.poketeambuilder.utils.enums.Game;

/** CRUD for {@link GameAbilityChange}. */
public interface GameAbilityChangeRepository extends BaseRepository<GameAbilityChange, GameAbilityChangeId> {

    List<GameAbilityChange> findByIdGame(Game game);
}
