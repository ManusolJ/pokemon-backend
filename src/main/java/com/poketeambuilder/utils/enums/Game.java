package com.poketeambuilder.utils.enums;

/**
 * The game whose battle mechanics a format follows. Matches the {@code game} CHECK constraints in
 * the database; the stored value is the constant's own name.
 *
 * <p>Each game also carries the rules a team is built with. Scarlet/Violet trains stats with
 * EVs; Champions with Stat Points, which a team stores in the same {@code ev_*} columns, fights
 * at level 50 with every IV at 31 and has no Terastallization. A team with no format follows Scarlet/Violet.</p>
 */
public enum Game implements ValuedEnum {
    SV("SV", "EVs", 252, 510, null, null, true),
    CHAMPIONS("CHAMPIONS", "Stat Points", 32, 66, 50, 31, false);

    private final String value;
    private final String trainingLabel;
    private final int maxPerStat;
    private final int maxTotal;
    private final Integer fixedLevel;
    private final Integer fixedIv;
    private final boolean tera;

    Game(String value, String trainingLabel, int maxPerStat, int maxTotal, Integer fixedLevel, Integer fixedIv, boolean tera) {
        this.value = value;
        this.trainingLabel = trainingLabel;
        this.maxPerStat = maxPerStat;
        this.maxTotal = maxTotal;
        this.fixedLevel = fixedLevel;
        this.fixedIv = fixedIv;
        this.tera = tera;
    }

    @Override
    public String getValue() {
        return value;
    }

    /** "EVs" or "Stat Points", for messages. */
    public String trainingLabel() {
        return trainingLabel;
    }

    public int maxPerStat() {
        return maxPerStat;
    }

    public int maxTotal() {
        return maxTotal;
    }

    /** The level every Pokemon battles at, or {@code null} when the player picks it. */
    public Integer fixedLevel() {
        return fixedLevel;
    }

    /** The IV every stat has, or {@code null} when the player picks them. */
    public Integer fixedIv() {
        return fixedIv;
    }

    public boolean hasTera() {
        return tera;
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
