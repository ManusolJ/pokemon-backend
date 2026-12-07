package com.poketeambuilder.utils.identity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Guards the characters a username may use. Keep in step with the frontend's USERNAME_PATTERN. */
class UsernameRulesTest {

    @ParameterizedTest
    @ValueSource(strings = { "ash", "Ash_Ketchum", "red.blue", "mr-mime", "trainer_2026" })
    @DisplayName("Letters, digits, dots, hyphens and underscores are allowed")
    void allowsPlainNames(String username) {
        assertThat(UsernameRules.isAllowed(username)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = { "ash@kanto", " ash", "ash ", "ash ketchum", "ash​", "аsh", "ash!", "" })
    @DisplayName("An @, whitespace, zero-width or look-alike characters are refused")
    void refusesConfusableNames(String username) {
        assertThat(UsernameRules.isAllowed(username)).isFalse();
    }
}
