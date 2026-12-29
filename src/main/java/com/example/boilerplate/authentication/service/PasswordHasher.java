package com.example.boilerplate.authentication.service;

import com.example.boilerplate.common.validation.PasswordConstraintValidator;
import com.example.boilerplate.security.token.SecureTokens;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordHasher {

    private final PasswordEncoder encoder;
    private final String dummyHash;

    public PasswordHasher(PasswordEncoder encoder) {
        this.encoder = encoder;
        this.dummyHash = encoder.encode(SecureTokens.generate());
    }

    public String hash(String raw) {
        return encoder.encode(raw);
    }

    /** Always performs one hash comparison so response timing does not reveal whether an account exists. */
    public boolean matches(String raw, String hash) {
        boolean usable = hash != null && !PasswordConstraintValidator.exceedsMaxBytes(raw);
        boolean result = encoder.matches(usable ? raw : "", usable ? hash : dummyHash);
        return usable && result;
    }
}
