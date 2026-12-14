package com.poketeambuilder.repositories;

import java.util.List;

import com.poketeambuilder.entities.GameMoveChange;
import com.poketeambuilder.entities.compositeIDs.GameMoveChangeId;

import com.poketeambuilder.utils.enums.Game;

/** CRUD for {@link GameMoveChange}. */
public interface GameMoveChangeRepository extends BaseRepository<GameMoveChange, GameMoveChangeId> {

    List<GameMoveChange> findByIdGame(Game game);
}
