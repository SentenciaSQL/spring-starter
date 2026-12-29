package com.example.boilerplate.config.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        @NotNull List<String> publicEndpoints,
        @Min(4) @Max(16) int bcryptStrength,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Headers headers,
        @Valid @NotNull Lockout lockout,
        @Valid @NotNull RateLimit rateLimit) {

    public record Cors(
            @NotNull List<String> allowedOrigins,
            @NotNull List<String> allowedMethods,
            @NotNull List<String> allowedHeaders,
            @NotNull List<String> exposedHeaders,
            boolean allowCredentials,
            @NotNull Duration maxAge) {
    }

    public record Headers(
            @NotBlank String contentSecurityPolicy,
            @NotBlank String docsContentSecurityPolicy,
            @NotBlank String permissionsPolicy,
            @NotNull Duration hstsMaxAge) {
    }

    /** @param duration how long an automatic lock lasts; zero keeps the account locked until unlocked */
    public record Lockout(@Min(1) int maxFailedAttempts, @NotNull Duration duration) {
    }

    public record RateLimit(
            boolean enabled,
            @Min(1) int capacity,
            @NotNull Duration refillPeriod,
            @Min(100) int maxTrackedClients,
            @NotNull List<String> paths) {
    }
}
