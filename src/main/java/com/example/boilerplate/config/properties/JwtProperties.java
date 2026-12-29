package com.example.boilerplate.config.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param secret base64-encoded HMAC key (at least 256 bits) for HS256
 * @param privateKey PEM PKCS#8 RSA private key for RS256
 * @param publicKey PEM X.509 RSA public key for RS256
 * @param allowEphemeralKey generate a throwaway key at startup when none is configured (non-production only)
 */
@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(
        @NotBlank String issuer,
        @NotBlank String audience,
        String secret,
        String privateKey,
        String publicKey,
        boolean allowEphemeralKey,
        @NotNull Duration accessTokenTtl,
        @NotNull Duration clockSkew) {

    @Override
    public String toString() {
        return "JwtProperties[issuer=" + issuer + ", audience=" + audience + ", accessTokenTtl=" + accessTokenTtl + "]";
    }
}
