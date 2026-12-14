package com.poketeambuilder.utils.enums;

import java.time.LocalDate;

/** Where a format stands on a given day, worked out from its dates. Never stored. */
public enum FormatStatus {
    UPCOMING,
    CURRENT,
    OUTDATED;

    /**
     * A missing start date means "already started" and a missing end date "never ends", so a
     * format with no dates is always current. Both dates are inclusive.
     */
    public static FormatStatus of(LocalDate startsOn, LocalDate endsOn, LocalDate today) {
        if (startsOn != null && today.isBefore(startsOn)) {
            return UPCOMING;
        }
        if (endsOn != null && today.isAfter(endsOn)) {
            return OUTDATED;
        }
        return CURRENT;
    }
}
