package com.poketeambuilder.utils.enums;

/** Singles or Doubles. The stored value is the constant's own name. */
public enum BattleStyle implements ValuedEnum {
    SINGLES("SINGLES"),
    DOUBLES("DOUBLES");

    private final String value;

    BattleStyle(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    /** Strict, case-insensitive parse. Throws on anything unrecognised. */
    public static BattleStyle fromValue(String value) {
        for (BattleStyle style : values()) {
            if (style.value.equalsIgnoreCase(value)) {
                return style;
            }
        }
        throw new IllegalArgumentException("Unknown battle style: " + value);
    }
}
