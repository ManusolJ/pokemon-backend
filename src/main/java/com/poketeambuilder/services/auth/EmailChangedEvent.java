package com.poketeambuilder.services.auth;

/**
 * Published when an account's email address changes. Handled after commit, so the notice to
 * the old address only goes out once the change is real.
 *
 * @param byAdministrator whether an administrator made the change rather than the owner, which
 * changes what the notice tells the old address
 */
public record EmailChangedEvent(String username, String oldEmail, boolean byAdministrator) {
}
