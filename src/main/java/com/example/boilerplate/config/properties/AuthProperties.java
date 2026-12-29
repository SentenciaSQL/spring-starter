package com.example.boilerplate.config.properties;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param refreshTokenTtl idle lifetime of each issued refresh token
 * @param sessionMaxLifetime absolute lifetime of a session regardless of refreshes
 * @param maxSessionsPerUser oldest sessions beyond this limit are revoked on login
 */
@Validated
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        @NotNull Duration refreshTokenTtl,
        @NotNull Duration sessionMaxLifetime,
        @Min(1) int maxSessionsPerUser,
        @NotNull Duration activationTokenTtl,
        @NotNull Duration emailVerificationTokenTtl,
        @NotNull Duration passwordResetTokenTtl,
        @NotNull Duration emailCooldown,
        boolean requireVerifiedEmail,
        @NotNull Duration expiredTokenRetention) {
}
