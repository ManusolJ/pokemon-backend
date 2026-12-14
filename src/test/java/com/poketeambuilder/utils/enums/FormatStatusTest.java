package com.poketeambuilder.utils.enums;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

class FormatStatusTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 2);
    private static final LocalDate END = LocalDate.of(2027, 3, 3);

    @Test
    @DisplayName("Both dates count as part of the format's run")
    void datesAreInclusive() {
        assertThat(FormatStatus.of(START, END, START)).isEqualTo(FormatStatus.CURRENT);
        assertThat(FormatStatus.of(START, END, END)).isEqualTo(FormatStatus.CURRENT);
    }

    @Test
    @DisplayName("Before the start it is upcoming; after the end it is outdated")
    void outsideTheRun() {
        assertThat(FormatStatus.of(START, END, START.minusDays(1))).isEqualTo(FormatStatus.UPCOMING);
        assertThat(FormatStatus.of(START, END, END.plusDays(1))).isEqualTo(FormatStatus.OUTDATED);
    }

    @Test
    @DisplayName("A format with no dates is always current")
    void noDates() {
        assertThat(FormatStatus.of(null, null, START)).isEqualTo(FormatStatus.CURRENT);
        assertThat(FormatStatus.of(null, END, END.plusDays(1))).isEqualTo(FormatStatus.OUTDATED);
    }
}
