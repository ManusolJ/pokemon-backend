package com.poketeambuilder.utils.identity;

import java.util.regex.Pattern;

/**
 * The characters a username may use: ASCII letters, digits, {@code .}, {@code _} and {@code -}.
 *
 * <p>An {@code @} would make the name unusable for login, which routes any identifier containing
 * one to the email lookup. Spaces, zero-width and look-alike characters would let one user pose
 * as another on public team listings. The length bounds stay on {@code @Size}.</p>
 */
public final class UsernameRules {

    public static final String PATTERN = "^[A-Za-z0-9_.-]+$";

    public static final String MESSAGE = "Username may only contain letters, numbers, dots, hyphens and underscores";

    private static final Pattern COMPILED = Pattern.compile(PATTERN);

    private UsernameRules() {
    }

    /** Whether {@code username} uses only the allowed characters. {@code null} is not allowed. */
    public static boolean isAllowed(String username) {
        return username != null && COMPILED.matcher(username).matches();
    }
}
