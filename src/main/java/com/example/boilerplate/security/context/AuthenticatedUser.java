package com.example.boilerplate.security.context;

import java.security.Principal;
import java.util.Set;
import java.util.UUID;

/** Principal attached to every authenticated request. */
public record AuthenticatedUser(
        UUID userId,
        UUID sessionId,
        String email,
        Set<String> roles,
        Set<String> permissions,
        boolean superAdmin) implements Principal {

    public AuthenticatedUser {
        roles = Set.copyOf(roles);
        permissions = Set.copyOf(permissions);
    }

    @Override
    public String getName() {
        return userId.toString();
    }

    public boolean hasPermission(String permission) {
        return superAdmin || permissions.contains(permission);
    }
}
