package com.example.boilerplate.authentication.service;

import com.example.boilerplate.config.properties.AuthProperties;
import com.example.boilerplate.exception.ForbiddenException;
import com.example.boilerplate.user.entity.User;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Single source of truth for whether an account may access the API. */
@Component
@RequiredArgsConstructor
public class AccountStatusPolicy {

    private final AuthProperties properties;

    public boolean isAllowed(User user, Instant now) {
        return violation(user, now).isEmpty();
    }

    public Optional<ForbiddenException> violation(User user, Instant now) {
        if (!user.isEnabled()) {
            return Optional.of(new ForbiddenException("ACCOUNT_DISABLED", "This account is disabled"));
        }
        if (user.isLocked(now)) {
            return Optional.of(new ForbiddenException("ACCOUNT_LOCKED", "This account is locked"));
        }
        if (properties.requireVerifiedEmail() && !user.isEmailVerified()) {
            return Optional.of(new ForbiddenException("EMAIL_NOT_VERIFIED", "Email address has not been verified"));
        }
        return Optional.empty();
    }
}
