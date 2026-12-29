package com.example.boilerplate.user.service;

import com.example.boilerplate.user.entity.User;
import java.util.UUID;

/** Port implemented by the authentication module to react to account administration. */
public interface UserAccountLifecycle {

    /** Issues and sends an activation or email verification link, whichever applies. */
    void sendOnboarding(User user);

    void revokeAccess(UUID userId, String reason);

    void invalidatePendingLinks(UUID userId);
}
