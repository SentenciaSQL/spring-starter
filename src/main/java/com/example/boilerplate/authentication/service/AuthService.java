package com.example.boilerplate.authentication.service;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.service.AuditEvent;
import com.example.boilerplate.audit.service.AuditService;
import com.example.boilerplate.authentication.dto.CurrentUserResponse;
import com.example.boilerplate.authentication.dto.LoginRequest;
import com.example.boilerplate.authentication.dto.SessionResponse;
import com.example.boilerplate.authentication.dto.TokenResponse;
import com.example.boilerplate.authentication.entity.RefreshToken;
import com.example.boilerplate.authentication.entity.UserSession;
import com.example.boilerplate.authentication.mapper.AuthMapper;
import com.example.boilerplate.authentication.repository.RefreshTokenRepository;
import com.example.boilerplate.authentication.repository.UserSessionRepository;
import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.exception.ApplicationException;
import com.example.boilerplate.exception.ForbiddenException;
import com.example.boilerplate.exception.ResourceNotFoundException;
import com.example.boilerplate.exception.UnauthorizedException;
import com.example.boilerplate.security.context.AuthenticatedUser;
import com.example.boilerplate.security.context.CurrentUserProvider;
import com.example.boilerplate.security.token.SecureTokens;
import com.example.boilerplate.user.entity.User;
import com.example.boilerplate.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final UserSessionRepository sessions;
    private final RefreshTokenRepository refreshTokens;
    private final SessionService sessionService;
    private final LoginAttemptService loginAttempts;
    private final AccountStatusPolicy statusPolicy;
    private final PasswordHasher passwordHasher;
    private final CurrentUserProvider currentUserProvider;
    private final AuditService auditService;
    private final AuthMapper mapper;
    private final Clock clock;

    /** Failed attempts and their audit trail must persist even though the login is rejected. */
    @Transactional(noRollbackFor = ApplicationException.class)
    public TokenResponse login(LoginRequest request) {
        String email = Texts.normalizeEmail(request.email());
        Optional<User> found = users.findByEmailForUpdate(email);
        boolean valid = passwordHasher.matches(request.password(), found.map(User::getPassword).orElse(null));

        if (found.isEmpty()) {
            auditService.record(AuditEvent.failure(AuditEventType.LOGIN_FAILURE)
                    .actorEmail(email).details("Unknown account").build());
            throw invalidCredentials();
        }
        User user = found.get();
        loginAttempts.releaseExpiredLock(user);
        if (!valid) {
            auditFailure(user, AuditEventType.LOGIN_FAILURE, "Invalid credentials");
            loginAttempts.registerFailure(user);
            throw invalidCredentials();
        }
        // Account status is revealed only to callers who proved knowledge of the password.
        Instant now = clock.instant();
        Optional<ForbiddenException> violation = statusPolicy.violation(user, now);
        if (violation.isPresent()) {
            auditFailure(user, AuditEventType.LOGIN_FAILURE, violation.get().getCode());
            throw violation.get();
        }
        user.recordSuccessfulLogin(now);
        TokenResponse tokens = sessionService.open(user.getId(), request.deviceName());
        auditSuccess(user, AuditEventType.LOGIN_SUCCESS, "Login successful");
        return tokens;
    }

    /** Revocation triggered by token reuse must persist even though the refresh is rejected. */
    @Transactional(noRollbackFor = ApplicationException.class)
    public TokenResponse refresh(String rawToken) {
        String hash = SecureTokens.hash(rawToken);
        UUID sessionId = refreshTokens.findSessionIdByTokenHash(hash).orElseThrow(AuthService::invalidRefresh);
        // Lock the owner first, then load token state, so concurrent refreshes are serialized.
        User user = sessions.findUserIdById(sessionId)
                .flatMap(users::findByIdForUpdate)
                .orElseThrow(AuthService::invalidRefresh);
        UserSession session = sessions.findById(sessionId).orElseThrow(AuthService::invalidRefresh);
        RefreshToken token = refreshTokens.findByTokenHash(hash).orElseThrow(AuthService::invalidRefresh);
        Instant now = clock.instant();

        if (!session.isActive(now)) {
            throw invalidRefresh();
        }
        if (token.isUsed()) {
            session.revoke(now, "TOKEN_REUSE");
            auditService.record(AuditEvent.failure(AuditEventType.TOKEN_REUSE_DETECTED)
                    .actorId(user.getId()).actorEmail(user.getEmail())
                    .targetType("SESSION").targetId(sessionId)
                    .details("Rotated refresh token reused; session revoked").build());
            throw invalidRefresh();
        }
        if (!token.getExpiresAt().isAfter(now) || !statusPolicy.isAllowed(user, now)) {
            throw invalidRefresh();
        }
        return sessionService.rotate(session, token);
    }

    @Transactional
    public void logout() {
        AuthenticatedUser principal = currentUserProvider.require();
        User user = lockUser(principal.userId());
        sessionService.revoke(user.getId(), principal.sessionId(), "LOGOUT");
        auditSuccess(user, AuditEventType.LOGOUT, "Logged out of session " + principal.sessionId());
    }

    @Transactional
    public void logoutAll() {
        User user = lockUser(currentUserProvider.require().userId());
        int revoked = sessionService.revokeAll(user.getId(), "LOGOUT_ALL");
        auditSuccess(user, AuditEventType.LOGOUT_ALL, "Revoked " + revoked + " session(s)");
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse me() {
        AuthenticatedUser principal = currentUserProvider.require();
        User user = users.findById(principal.userId())
                .orElseThrow(() -> new UnauthorizedException("UNAUTHORIZED", "Authentication is required"));
        return mapper.toCurrentUser(user, principal);
    }

    public List<SessionResponse> listSessions() {
        AuthenticatedUser principal = currentUserProvider.require();
        return sessionService.list(principal.userId(), principal.sessionId());
    }

    @Transactional
    public void revokeSession(UUID sessionId) {
        User user = lockUser(currentUserProvider.require().userId());
        if (!sessionService.revoke(user.getId(), sessionId, "USER_REVOKED")) {
            throw new ResourceNotFoundException("Session", sessionId);
        }
        auditSuccess(user, AuditEventType.SESSION_REVOKED, "Revoked session " + sessionId);
    }

    private User lockUser(UUID id) {
        return users.findByIdForUpdate(id)
                .orElseThrow(() -> new UnauthorizedException("UNAUTHORIZED", "Authentication is required"));
    }

    private void auditSuccess(User user, AuditEventType type, String details) {
        audit(AuditEvent.success(type), user, details);
    }

    private void auditFailure(User user, AuditEventType type, String details) {
        audit(AuditEvent.failure(type), user, details);
    }

    private void audit(AuditEvent.AuditEventBuilder event, User user, String details) {
        auditService.record(event.actorId(user.getId()).actorEmail(user.getEmail())
                .targetType("USER").targetId(user.getId()).details(details).build());
    }

    private static UnauthorizedException invalidCredentials() {
        return new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password");
    }

    private static UnauthorizedException invalidRefresh() {
        return new UnauthorizedException("INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired");
    }
}
