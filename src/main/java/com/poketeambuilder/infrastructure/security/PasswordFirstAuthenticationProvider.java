package com.poketeambuilder.infrastructure.security;

import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.core.userdetails.UserDetailsService;

import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Username-and-password authentication that checks the password before the account's status.
 *
 * <p>Spring's default checks whether an account is disabled before it looks at the password, so
 * a disabled account answered "account disabled" to any password at all, telling anyone who
 * tried which accounts exist and have been disabled. Here a wrong password always gets the same
 * "invalid credentials" as any other failure; only someone who knows the password learns the
 * account is disabled.</p>
 */
public class PasswordFirstAuthenticationProvider extends DaoAuthenticationProvider {

    public PasswordFirstAuthenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        super(userDetailsService);
        setPasswordEncoder(passwordEncoder);
        setPreAuthenticationChecks(user -> {
            // Nothing before the password check.
        });
        setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
    }
}
