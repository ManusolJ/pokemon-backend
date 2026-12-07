package com.poketeambuilder.dtos;

import com.poketeambuilder.dtos.auth.TokenResponseDto;
import com.poketeambuilder.dtos.auth.RefreshTokenRequestDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spring logs request and response bodies with {@code toString()} at DEBUG. The token records must
 * never put a live credential into a log line that way.
 */
class TokenDtoRedactionTest {

    @Test
    @DisplayName("A refresh request prints without its token")
    void refreshRequestIsRedacted() {
        assertThat(new RefreshTokenRequestDto("live-refresh-token").toString())
                .doesNotContain("live-refresh-token")
                .contains("<redacted>");
    }

    @Test
    @DisplayName("A token pair prints without either token")
    void tokenResponseIsRedacted() {
        String printed = new TokenResponseDto("live-access-token", "live-refresh-token", 900_000).toString();

        assertThat(printed).doesNotContain("live-access-token").doesNotContain("live-refresh-token");
        assertThat(printed).contains("expiresIn=900000");
    }
}
