package com.poketeambuilder.utils.enums;

/**
 * The game whose battle mechanics a format follows. Matches the {@code game} CHECK constraints in
 * the database; the stored value is the constant's own name.
 */
public enum Game implements ValuedEnum {
    SV("SV"),
    CHAMPIONS("CHAMPIONS");

    private final String value;

    Game(String value) {
        this.value = value;
    }

    @Override
    public String getValue() {
        return value;
    }

    /** Strict, case-insensitive parse. Throws on anything unrecognised. */
    public static Game fromValue(String value) {
        for (Game game : values()) {
            if (game.value.equalsIgnoreCase(value)) {
                return game;
            }
        }
        throw new IllegalArgumentException("Unknown game: " + value);
    }
}
