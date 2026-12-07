package com.poketeambuilder.dtos.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * Carries the raw refresh token. The server hashes and looks it up in {@code refresh_token}.
 */
public record RefreshTokenRequestDto(@NotBlank String refreshToken) {

    /**
     * Never prints the token. Spring logs request bodies with {@code toString()} at DEBUG, and a
     * record's default would write a live credential into the logs.
     */
    @Override
    public String toString() {
        return "RefreshTokenRequestDto[refreshToken=<redacted>]";
    }
}
