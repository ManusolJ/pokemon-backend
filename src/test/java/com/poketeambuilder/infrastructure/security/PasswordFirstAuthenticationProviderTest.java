package com.poketeambuilder.infrastructure.security;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A disabled account must look like any other account to someone who doesn't know its password.
 * Only the right password reveals that it is disabled.
 */
class PasswordFirstAuthenticationProviderTest {

    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    private final PasswordFirstAuthenticationProvider provider = new PasswordFirstAuthenticationProvider(
            username -> switch (username) {
                case "ash" -> user("ash", true);
                case "gary" -> user("gary", false);
                default -> throw new UsernameNotFoundException(username);
            },
            ENCODER);

    @Test
    @DisplayName("A wrong password on a disabled account is just invalid credentials")
    void wrongPasswordOnDisabledAccountRevealsNothing() {
        assertThatThrownBy(() -> provider.authenticate(token("gary", "guess")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @DisplayName("The right password on a disabled account is told the account is disabled")
    void rightPasswordOnDisabledAccountIsToldWhy() {
        assertThatThrownBy(() -> provider.authenticate(token("gary", "secret")))
                .isInstanceOf(DisabledException.class);
    }

    @Test
    @DisplayName("An enabled account with the right password signs in")
    void enabledAccountSignsIn() {
        Authentication result = provider.authenticate(token("ash", "secret"));

        assertThat(result.isAuthenticated()).isTrue();
    }

    private static UserDetails user(String username, boolean enabled) {
        return User.withUsername(username)
                .password(ENCODER.encode("secret"))
                .disabled(!enabled)
                .authorities(List.of())
                .build();
    }

    private static UsernamePasswordAuthenticationToken token(String username, String password) {
        return UsernamePasswordAuthenticationToken.unauthenticated(username, password);
    }
}
