package com.example.boilerplate.audit.service;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.entity.AuditOutcome;
import java.util.UUID;
import lombok.Builder;

/**
 * Description of a security-relevant event. {@code details} must never contain credentials or tokens.
 * When no actor is given, the currently authenticated user is recorded.
 */
@Builder
public record AuditEvent(
        AuditEventType type,
        AuditOutcome outcome,
        UUID actorId,
        String actorEmail,
        String targetType,
        Object targetId,
        String details) {

    public static AuditEventBuilder success(AuditEventType type) {
        return builder().type(type).outcome(AuditOutcome.SUCCESS);
    }

    public static AuditEventBuilder failure(AuditEventType type) {
        return builder().type(type).outcome(AuditOutcome.FAILURE);
    }
}
