package com.example.boilerplate.audit.service;

import com.example.boilerplate.audit.dto.AuditLogFilter;
import com.example.boilerplate.audit.dto.AuditLogResponse;
import com.example.boilerplate.audit.entity.AuditLog;
import com.example.boilerplate.audit.mapper.AuditLogMapper;
import com.example.boilerplate.audit.repository.AuditLogRepository;
import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.common.persistence.PageRequests;
import com.example.boilerplate.common.persistence.Specifications;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditQueryService {

    private static final Set<String> SORTABLE = Set.of("occurredAt", "eventType", "outcome");

    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(AuditLogFilter filter, Pageable pageable) {
        var specification = Specifications.<AuditLog>builder()
                .eq("eventType", filter.eventType())
                .eq("outcome", filter.outcome())
                .eq("actorId", filter.actorId())
                .eq("targetType", filter.targetType())
                .eq("targetId", filter.targetId())
                .gte("occurredAt", filter.from())
                .lte("occurredAt", filter.to())
                .build();
        return PageResponse.from(
                repository.findAll(specification, PageRequests.sanitize(pageable, SORTABLE)), mapper::toResponse);
    }
}
