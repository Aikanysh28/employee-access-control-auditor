package com.company.accessauditor.common.security;

import java.util.Optional;
import java.util.UUID;

/**
 * Gives business modules the current application user without depending on Spring Security details.
 */
public interface CurrentUserProvider {

    /**
     * Returns the authenticated user, or empty for system-initiated work such as scheduled audits.
     */
    Optional<AuthenticatedUser> currentUser();

    default Optional<UUID> currentUserId() {
        return currentUser().map(AuthenticatedUser::id);
    }
}
