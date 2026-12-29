package com.example.boilerplate.audit.dto;

import com.example.boilerplate.audit.entity.AuditEventType;
import com.example.boilerplate.audit.entity.AuditOutcome;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record AuditLogFilter(
        AuditEventType eventType,
        AuditOutcome outcome,
        UUID actorId,
        @Size(max = 50) String targetType,
        @Size(max = 100) String targetId,
        Instant from,
        Instant to) {
}
