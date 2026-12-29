package com.example.boilerplate.config.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Link templates must contain the {@code {token}} placeholder. */
@Validated
@ConfigurationProperties(prefix = "app.notification")
public record NotificationProperties(
        @NotBlank String from,
        @NotBlank String activationUrl,
        @NotBlank String verificationUrl,
        @NotBlank String passwordResetUrl) {
}
