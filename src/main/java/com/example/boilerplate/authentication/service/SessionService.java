package com.example.boilerplate.authentication.service;

import com.example.boilerplate.authentication.dto.SessionResponse;
import com.example.boilerplate.authentication.dto.TokenResponse;
import com.example.boilerplate.authentication.entity.RefreshToken;
import com.example.boilerplate.authentication.entity.UserSession;
import com.example.boilerplate.authentication.mapper.AuthMapper;
import com.example.boilerplate.authentication.repository.RefreshTokenRepository;
import com.example.boilerplate.authentication.repository.UserSessionRepository;
import com.example.boilerplate.common.web.ClientInfo;
import com.example.boilerplate.config.properties.AuthProperties;
import com.example.boilerplate.security.jwt.AccessToken;
import com.example.boilerplate.security.jwt.AccessTokenIssuer;
import com.example.boilerplate.security.jwt.SessionValidator;
import com.example.boilerplate.security.token.SecureTokens;
import com.example.boilerplate.user.repository.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Manages device sessions and their refresh tokens. Mutating callers must hold the lock on the user row. */
@Service
@RequiredArgsConstructor
public class SessionService implements SessionValidator {

    private final UserSessionRepository sessions;
    private final RefreshTokenRepository refreshTokens;
    private final UserRepository users;
    private final AccountStatusPolicy statusPolicy;
    private final AccessTokenIssuer accessTokenIssuer;
    private final AuthMapper mapper;
    private final AuthProperties properties;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findActiveSessionOwner(UUID userId, UUID sessionId) {
        Instant now = clock.instant();
        return sessions.findById(sessionId)
                .filter(session -> session.getUserId().equals(userId) && session.isActive(now))
                .flatMap(session -> users.findById(userId))
                .filter(user -> statusPolicy.isAllowed(user, now))
                .map(user -> user.getEmail());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public TokenResponse open(UUID userId, String deviceName) {
        Instant now = clock.instant();
        sessions.findActiveByUserId(userId, now).stream()
                .skip(properties.maxSessionsPerUser() - 1L)
                .forEach(session -> session.revoke(now, "SESSION_LIMIT"));
        ClientInfo client = ClientInfo.current();
        UserSession session = sessions.save(new UserSession(userId, deviceName, client.userAgent(),
                client.ipAddress(), now, now.plus(properties.sessionMaxLifetime())));
        return issueTokens(session, now);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public TokenResponse rotate(UserSession session, RefreshToken token) {
        Instant now = clock.instant();
        token.markUsed(now);
        session.touch(now, ClientInfo.current().ipAddress());
        return issueTokens(session, now);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> list(UUID userId, UUID currentSessionId) {
        return sessions.findActiveByUserId(userId, clock.instant()).stream()
                .map(session -> mapper.toSession(session, session.getId().equals(currentSessionId)))
                .toList();
    }

    /** @return whether an active session owned by the user was revoked */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean revoke(UUID userId, UUID sessionId, String reason) {
        Instant now = clock.instant();
        Optional<UserSession> session = sessions.findById(sessionId)
                .filter(s -> s.getUserId().equals(userId) && s.isActive(now));
        session.ifPresent(s -> s.revoke(now, reason));
        return session.isPresent();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int revokeAll(UUID userId, String reason) {
        return sessions.revokeAllByUserId(userId, clock.instant(), reason);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int revokeOthers(UUID userId, UUID keptSessionId, String reason) {
        return sessions.revokeOthersByUserId(userId, keptSessionId, clock.instant(), reason);
    }

    private TokenResponse issueTokens(UserSession session, Instant now) {
        String raw = SecureTokens.generate();
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        if (expiresAt.isAfter(session.getExpiresAt())) {
            expiresAt = session.getExpiresAt();
        }
        refreshTokens.save(new RefreshToken(session.getId(), SecureTokens.hash(raw), now, expiresAt));
        AccessToken access = accessTokenIssuer.issue(session.getUserId(), session.getId());
        return new TokenResponse(access.value(), raw, "Bearer",
                access.expiresIn().toSeconds(), Duration.between(now, expiresAt).toSeconds());
    }
}
