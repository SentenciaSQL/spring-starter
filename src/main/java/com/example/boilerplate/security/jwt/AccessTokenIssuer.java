package com.example.boilerplate.security.jwt;

import java.util.UUID;

public interface AccessTokenIssuer {

    AccessToken issue(UUID userId, UUID sessionId);
}
