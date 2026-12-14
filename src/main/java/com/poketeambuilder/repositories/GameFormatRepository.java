package com.poketeambuilder.repositories;

import com.poketeambuilder.entities.GameFormat;

/** CRUD + specification queries for {@link GameFormat}. */
public interface GameFormatRepository extends BaseRepository<GameFormat, Integer> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Integer id);
}
