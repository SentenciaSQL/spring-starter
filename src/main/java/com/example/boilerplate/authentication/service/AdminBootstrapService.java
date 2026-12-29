package com.example.boilerplate.authentication.service;

import com.example.boilerplate.authentication.dto.SetupRequest;
import com.example.boilerplate.authentication.repository.BootstrapStateRepository;
import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.common.validation.PasswordConstraintValidator;
import com.example.boilerplate.config.properties.BootstrapProperties;
import com.example.boilerplate.exception.ConflictException;
import com.example.boilerplate.exception.ForbiddenException;
import com.example.boilerplate.security.token.SecureTokens;
import com.example.boilerplate.user.service.UserService;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provisions the first super administrator exactly once, either from environment-provided
 * credentials or through a one-time setup token.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminBootstrapService {

    private final BootstrapStateRepository stateRepository;
    private final UserService userService;
    private final BootstrapProperties properties;
    private final Validator validator;
    private final Clock clock;

    @Transactional
    public void initialize() {
        BootstrapStateRepository.State state = stateRepository.lock();
        if (state.completed() || userService.superAdminExists()) {
            stateRepository.complete(clock.instant());
            return;
        }
        BootstrapProperties.Admin admin = properties.admin();
        boolean hasEmail = Texts.hasText(admin.email());
        boolean hasPassword = Texts.hasText(admin.password());
        if (hasEmail != hasPassword) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD must be set together");
        }
        if (hasEmail) {
            if (!validator.validate(new AdminEmail(admin.email().trim())).isEmpty()) {
                throw new IllegalStateException("BOOTSTRAP_ADMIN_EMAIL is not a valid email address");
            }
            if (!PasswordConstraintValidator.isCompliant(admin.password())) {
                throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD does not meet the password policy");
            }
            String name = Texts.hasText(admin.name()) ? Texts.truncate(admin.name(), 150) : "Administrator";
            userService.provisionSuperAdmin(name, admin.email(), admin.password());
            stateRepository.complete(clock.instant());
            log.info("Initial super administrator provisioned from configuration");
        } else if (properties.setupEnabled()) {
            String token = SecureTokens.generate();
            stateRepository.storeSetupToken(SecureTokens.hash(token));
            // Intentional one-time disclosure: the operator needs this value to claim a fresh installation.
            log.warn("No administrator exists. Complete setup via POST /api/v1/setup with one-time setup token: {}", token);
        } else {
            stateRepository.storeSetupToken(null);
            log.warn("No administrator exists and one-time setup is disabled. "
                    + "Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD.");
        }
    }

    @Transactional
    public void completeSetup(SetupRequest request) {
        BootstrapStateRepository.State state = stateRepository.lock();
        if (state.completed() || userService.superAdminExists()) {
            throw new ConflictException("SETUP_COMPLETED", "Initial setup has already been completed");
        }
        if (!properties.setupEnabled() || !SecureTokens.matches(request.setupToken(), state.setupTokenHash())) {
            throw new ForbiddenException("INVALID_SETUP_TOKEN", "Invalid setup token");
        }
        userService.provisionSuperAdmin(request.name(), request.email(), request.password());
        stateRepository.complete(clock.instant());
    }

    private record AdminEmail(@Email @Size(max = 254) String email) {
    }
}
