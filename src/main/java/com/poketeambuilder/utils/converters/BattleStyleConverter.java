package com.poketeambuilder.utils.converters;

import com.poketeambuilder.utils.enums.BattleStyle;

import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class BattleStyleConverter extends ValuedEnumConverter<BattleStyle> {

    @Override
    protected BattleStyle fromValue(String value) {
        return BattleStyle.fromValue(value);
    }
}
