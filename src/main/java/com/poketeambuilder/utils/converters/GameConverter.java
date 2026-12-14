package com.poketeambuilder.utils.converters;

import com.poketeambuilder.utils.enums.Game;

import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class GameConverter extends ValuedEnumConverter<Game> {

    @Override
    protected Game fromValue(String value) {
        return Game.fromValue(value);
    }
}
