package com.example.boilerplate.security.jwt;

import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.config.properties.JwtProperties;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtAudienceValidator;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    private static final int MIN_HMAC_BYTES = 32;
    private static final int MIN_RSA_BITS = 2048;

    @Bean
    JwtKeys jwtKeys(JwtProperties properties) {
        if (properties.accessTokenTtl().isNegative() || properties.accessTokenTtl().isZero()) {
            throw new IllegalStateException("app.security.jwt.access-token-ttl must be positive");
        }
        boolean hasRsa = Texts.hasText(properties.privateKey()) || Texts.hasText(properties.publicKey());
        boolean hasSecret = Texts.hasText(properties.secret());
        if (hasRsa && hasSecret) {
            throw new IllegalStateException("Configure either a JWT secret or an RSA key pair, not both");
        }
        if (hasRsa) {
            return rsaKeys(properties);
        }
        if (hasSecret) {
            return hmacKeys(decodeSecret(properties.secret()));
        }
        if (!properties.allowEphemeralKey()) {
            throw new IllegalStateException("No JWT signing key configured. Set JWT_SECRET or JWT_PRIVATE_KEY/JWT_PUBLIC_KEY");
        }
        log.warn("No JWT signing key configured; using an ephemeral key. Tokens will not survive a restart.");
        byte[] key = new byte[MIN_HMAC_BYTES];
        new SecureRandom().nextBytes(key);
        return hmacKeys(key);
    }

    @Bean
    JwtEncoder jwtEncoder(JwtKeys keys) {
        return keys.encoder();
    }

    @Bean
    JwtDecoder jwtDecoder(JwtKeys keys, JwtProperties properties, Clock clock) {
        JwtTimestampValidator timestamps = new JwtTimestampValidator(properties.clockSkew());
        timestamps.setAllowEmptyExpiryClaim(false);
        timestamps.setClock(clock);
        keys.decoder().setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps,
                new JwtIssuerValidator(properties.issuer()),
                new JwtAudienceValidator(properties.audience()),
                new JwtClaimValidator<Object>(JwtClaimNames.SUB, JwtConfig::present),
                new JwtClaimValidator<Object>(JwtAccessTokenIssuer.SESSION_CLAIM, JwtConfig::present)));
        return keys.decoder();
    }

    private static boolean present(Object value) {
        return value instanceof String text && !text.isBlank();
    }

    private static byte[] decodeSecret(String secret) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(secret.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("JWT_SECRET must be base64-encoded (e.g. `openssl rand -base64 48`)");
        }
        if (key.length < MIN_HMAC_BYTES) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes");
        }
        return key;
    }

    private static JwtKeys hmacKeys(byte[] key) {
        SecretKey secretKey = new SecretKeySpec(key, "HmacSHA256");
        return new JwtKeys(MacAlgorithm.HS256,
                NimbusJwtEncoder.withSecretKey(secretKey).algorithm(MacAlgorithm.HS256).build(),
                NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build());
    }

    private static JwtKeys rsaKeys(JwtProperties properties) {
        if (!Texts.hasText(properties.privateKey()) || !Texts.hasText(properties.publicKey())) {
            throw new IllegalStateException("Both JWT_PRIVATE_KEY and JWT_PUBLIC_KEY are required for RS256");
        }
        RSAPrivateKey privateKey = RsaKeyConverters.pkcs8().convert(pem(properties.privateKey()));
        RSAPublicKey publicKey = RsaKeyConverters.x509().convert(pem(properties.publicKey()));
        if (publicKey.getModulus().bitLength() < MIN_RSA_BITS) {
            throw new IllegalStateException("RSA keys must be at least 2048 bits");
        }
        if (!publicKey.getModulus().equals(privateKey.getModulus())) {
            throw new IllegalStateException("JWT_PRIVATE_KEY and JWT_PUBLIC_KEY do not form a key pair");
        }
        return new JwtKeys(SignatureAlgorithm.RS256,
                NimbusJwtEncoder.withKeyPair(publicKey, privateKey).algorithm(SignatureAlgorithm.RS256).build(),
                NimbusJwtDecoder.withPublicKey(publicKey).signatureAlgorithm(SignatureAlgorithm.RS256).build());
    }

    /** Accepts PEM values whose line breaks were escaped as literal "\n" in environment variables. */
    private static InputStream pem(String value) {
        return new ByteArrayInputStream(value.replace("\\n", "\n").trim().getBytes(StandardCharsets.US_ASCII));
    }
}
