package com.example.boilerplate.authentication.service;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.service.AuditEvent;
import com.example.boilerplate.audit.service.AuditService;
import com.example.boilerplate.config.properties.SecurityProperties;
import com.example.boilerplate.user.entity.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final SecurityProperties properties;
    private final AuditService auditService;
    private final Clock clock;

    /** Clears an expired temporary lock. */
    public void releaseExpiredLock(User user) {
        if (!user.isAccountNonLocked() && !user.isLocked(clock.instant())) {
            user.unlock();
        }
    }

    public void registerFailure(User user) {
        Instant now = clock.instant();
        if (user.isLocked(now)) {
            return;
        }
        SecurityProperties.Lockout lockout = properties.lockout();
        user.recordFailedLogin();
        if (user.getFailedLoginAttempts() >= lockout.maxFailedAttempts()) {
            Duration duration = lockout.duration();
            user.lock(duration.isZero() ? null : now.plus(duration));
            auditService.record(AuditEvent.success(AuditEventType.ACCOUNT_LOCKED)
                    .actorId(user.getId()).actorEmail(user.getEmail())
                    .targetType("USER").targetId(user.getId())
                    .details("Locked after " + user.getFailedLoginAttempts() + " failed attempts").build());
        }
    }
}
