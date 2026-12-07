package com.poketeambuilder.dtos.auth;

/**
 * The token pair issued on login, registration and refresh.
 */
public record TokenResponseDto(String accessToken, String refreshToken, long expiresIn) {

    /**
     * Never prints the tokens. Spring logs response bodies with {@code toString()} at DEBUG, and a
     * record's default would write live credentials into the logs.
     */
    @Override
    public String toString() {
        return "TokenResponseDto[accessToken=<redacted>, refreshToken=<redacted>, expiresIn=" + expiresIn + "]";
    }
}
