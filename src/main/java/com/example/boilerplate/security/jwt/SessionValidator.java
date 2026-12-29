package com.example.boilerplate.security.jwt;

import java.util.Optional;
import java.util.UUID;

/** Port implemented by the authentication module to confirm that a token's session is still valid. */
public interface SessionValidator {

    /** @return the owner's email when the session is active and the account may access the API */
    Optional<String> findActiveSessionOwner(UUID userId, UUID sessionId);
}
