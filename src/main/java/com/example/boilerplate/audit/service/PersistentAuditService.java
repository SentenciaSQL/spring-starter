package com.example.boilerplate.audit.service;

import com.example.boilerplate.audit.entity.AuditLog;
import com.example.boilerplate.audit.repository.AuditLogRepository;
import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.common.web.ClientInfo;
import com.example.boilerplate.security.context.AuthenticatedUser;
import com.example.boilerplate.security.context.CurrentUserProvider;
import java.time.Clock;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists audit events within the caller's transaction, so an event commits or rolls back together
 * with the change it describes. Callers that audit failures must not roll back on those failures.
 */
@Service
@RequiredArgsConstructor
public class PersistentAuditService implements AuditService {

    private static final Pattern JWT_PATTERN = Pattern.compile("eyJ[\\w-]+\\.[\\w-]+\\.[\\w-]*");

    private final AuditLogRepository repository;
    private final CurrentUserProvider currentUserProvider;
    private final Clock clock;

    @Override
    @Transactional
    public void record(AuditEvent event) {
        AuthenticatedUser current = currentUserProvider.find().orElse(null);
        boolean useCurrent = event.actorId() == null && event.actorEmail() == null && current != null;
        ClientInfo client = ClientInfo.current();
        AuditLog entry = AuditLog.builder()
                .eventType(event.type())
                .outcome(event.outcome())
                .actorId(useCurrent ? current.userId() : event.actorId())
                .actorEmail(Texts.truncate(useCurrent ? current.email() : event.actorEmail(), 254))
                .targetType(event.targetType())
                .targetId(event.targetId() == null ? null : Texts.truncate(event.targetId().toString(), 100))
                .details(sanitize(event.details()))
                .ipAddress(client.ipAddress())
                .userAgent(client.userAgent())
                .occurredAt(clock.instant())
                .build();
        repository.save(entry);
    }

    private static String sanitize(String details) {
        return details == null ? null : Texts.truncate(JWT_PATTERN.matcher(details).replaceAll("[REDACTED]"), 2000);
    }
}
