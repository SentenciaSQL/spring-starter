package com.example.boilerplate.audit.dto;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.entity.AuditOutcome;
import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        AuditEventType eventType,
        AuditOutcome outcome,
        UUID actorId,
        String actorEmail,
        String targetType,
        String targetId,
        String details,
        String ipAddress,
        String userAgent,
        Instant occurredAt) {
}
