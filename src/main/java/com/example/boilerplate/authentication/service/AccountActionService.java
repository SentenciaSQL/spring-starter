package com.example.boilerplate.authentication.service;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.service.AuditEvent;
import com.example.boilerplate.audit.service.AuditService;
import com.example.boilerplate.authentication.dto.ChangePasswordRequest;
import com.example.boilerplate.authentication.entity.ActionToken;
import com.example.boilerplate.authentication.entity.ActionTokenType;
import com.example.boilerplate.authentication.repository.ActionTokenRepository;
import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.config.properties.AuthProperties;
import com.example.boilerplate.exception.BadRequestException;
import com.example.boilerplate.exception.ForbiddenException;
import com.example.boilerplate.exception.UnauthorizedException;
import com.example.boilerplate.notification.service.Notification;
import com.example.boilerplate.notification.service.NotificationDispatcher;
import com.example.boilerplate.notification.service.NotificationType;
import com.example.boilerplate.security.context.AuthenticatedUser;
import com.example.boilerplate.security.context.CurrentUserProvider;
import com.example.boilerplate.security.token.SecureTokens;
import com.example.boilerplate.user.entity.User;
import com.example.boilerplate.user.repository.UserRepository;
import com.example.boilerplate.user.service.UserAccountLifecycle;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Activation, email verification and password lifecycle. */
@Service
@RequiredArgsConstructor
@Transactional
public class AccountActionService implements UserAccountLifecycle {

    private final UserRepository users;
    private final ActionTokenRepository tokens;
    private final SessionService sessionService;
    private final LoginAttemptService loginAttempts;
    private final PasswordHasher passwordHasher;
    private final NotificationDispatcher notifications;
    private final CurrentUserProvider currentUserProvider;
    private final AuditService auditService;
    private final AuthProperties properties;
    private final Clock clock;

    @Override
    public void sendOnboarding(User user) {
        issue(user, onboardingType(user));
    }

    @Override
    public void revokeAccess(UUID userId, String reason) {
        sessionService.revokeAll(userId, reason);
    }

    @Override
    public void invalidatePendingLinks(UUID userId) {
        tokens.invalidateAll(userId, clock.instant());
    }

    public void activate(String rawToken, String newPassword) {
        User user = consume(rawToken, ActionTokenType.ACCOUNT_ACTIVATION);
        user.changePassword(passwordHasher.hash(newPassword));
        user.verifyEmail();
        audit(user, AuditEventType.ACCOUNT_ACTIVATED, "Account activated");
    }

    public void verifyEmail(String rawToken) {
        User user = consume(rawToken, ActionTokenType.EMAIL_VERIFICATION);
        user.verifyEmail();
        audit(user, AuditEventType.EMAIL_VERIFIED, "Email address verified");
    }

    /** Silently ignores unknown or already verified addresses to avoid account enumeration. */
    public void resendVerification(String email) {
        users.findByEmailForUpdate(Texts.normalizeEmail(email))
                .filter(user -> user.isEnabled() && !user.isEmailVerified())
                .filter(user -> !inCooldown(user, onboardingType(user)))
                .ifPresent(this::sendOnboarding);
    }

    /** Silently ignores ineligible addresses to avoid account enumeration. */
    public void forgotPassword(String email) {
        users.findByEmailForUpdate(Texts.normalizeEmail(email))
                .filter(user -> user.isEnabled() && user.isActivated())
                .filter(user -> !inCooldown(user, ActionTokenType.PASSWORD_RESET))
                .ifPresent(user -> {
                    issue(user, ActionTokenType.PASSWORD_RESET);
                    audit(user, AuditEventType.PASSWORD_RESET_REQUESTED, "Password reset requested");
                });
    }

    public void resetPassword(String rawToken, String newPassword) {
        User user = consume(rawToken, ActionTokenType.PASSWORD_RESET);
        user.changePassword(passwordHasher.hash(newPassword));
        // Possession of the emailed token proves control of the mailbox.
        user.verifyEmail();
        // Clear brute-force lockouts but keep indefinite administrative locks.
        if (user.isAccountNonLocked() || user.getLockedUntil() != null) {
            user.unlock();
        }
        sessionService.revokeAll(user.getId(), "PASSWORD_RESET");
        notifyPasswordChanged(user);
        audit(user, AuditEventType.PASSWORD_RESET, "Password reset; all sessions revoked");
    }

    @Transactional(noRollbackFor = InvalidCurrentPasswordException.class)
    public void changePassword(ChangePasswordRequest request) {
        AuthenticatedUser principal = currentUserProvider.require();
        User user = users.findByIdForUpdate(principal.userId())
                .orElseThrow(() -> new UnauthorizedException("UNAUTHORIZED", "Authentication is required"));
        loginAttempts.releaseExpiredLock(user);
        if (user.isLocked(clock.instant())) {
            throw new ForbiddenException("ACCOUNT_LOCKED", "This account is locked");
        }
        if (!passwordHasher.matches(request.currentPassword(), user.getPassword())) {
            auditService.record(AuditEvent.failure(AuditEventType.PASSWORD_CHANGED)
                    .targetType("USER").targetId(user.getId()).details("Current password incorrect").build());
            loginAttempts.registerFailure(user);
            throw new InvalidCurrentPasswordException();
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("PASSWORD_UNCHANGED", "New password must differ from the current password");
        }
        user.changePassword(passwordHasher.hash(request.newPassword()));
        user.unlock();
        tokens.invalidate(user.getId(), ActionTokenType.PASSWORD_RESET, clock.instant());
        sessionService.revokeOthers(user.getId(), principal.sessionId(), "PASSWORD_CHANGED");
        notifyPasswordChanged(user);
        audit(user, AuditEventType.PASSWORD_CHANGED, "Password changed; other sessions revoked");
    }

    private void issue(User user, ActionTokenType type) {
        Instant now = clock.instant();
        Duration ttl = switch (type) {
            case ACCOUNT_ACTIVATION -> properties.activationTokenTtl();
            case EMAIL_VERIFICATION -> properties.emailVerificationTokenTtl();
            case PASSWORD_RESET -> properties.passwordResetTokenTtl();
        };
        tokens.invalidate(user.getId(), type, now);
        String raw = SecureTokens.generate();
        tokens.save(new ActionToken(user.getId(), type, SecureTokens.hash(raw), now, now.plus(ttl)));
        notifications.dispatch(new Notification(
                NotificationType.valueOf(type.name()), user.getEmail(), user.getName(), raw, ttl));
    }

    private User consume(String rawToken, ActionTokenType type) {
        String hash = SecureTokens.hash(rawToken);
        User user = tokens.findUserIdByTokenHash(hash, type)
                .flatMap(users::findByIdForUpdate)
                .filter(User::isEnabled)
                .orElseThrow(AccountActionService::invalidToken);
        Instant now = clock.instant();
        ActionToken token = tokens.findByTokenHash(hash)
                .filter(t -> t.isUsable(now))
                .orElseThrow(AccountActionService::invalidToken);
        token.markUsed(now);
        return user;
    }

    private boolean inCooldown(User user, ActionTokenType type) {
        return tokens.existsByUserIdAndTypeAndCreatedAtAfter(
                user.getId(), type, clock.instant().minus(properties.emailCooldown()));
    }

    private void notifyPasswordChanged(User user) {
        notifications.dispatch(new Notification(
                NotificationType.PASSWORD_CHANGED, user.getEmail(), user.getName(), null, null));
    }

    private void audit(User user, AuditEventType type, String details) {
        auditService.record(AuditEvent.success(type).actorId(user.getId()).actorEmail(user.getEmail())
                .targetType("USER").targetId(user.getId()).details(details).build());
    }

    private static ActionTokenType onboardingType(User user) {
        return user.isActivated() ? ActionTokenType.EMAIL_VERIFICATION : ActionTokenType.ACCOUNT_ACTIVATION;
    }

    private static BadRequestException invalidToken() {
        return new BadRequestException("INVALID_OR_EXPIRED_TOKEN", "The token is invalid or has expired");
    }

    static final class InvalidCurrentPasswordException extends BadRequestException {
        InvalidCurrentPasswordException() {
            super("INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }
    }
}
