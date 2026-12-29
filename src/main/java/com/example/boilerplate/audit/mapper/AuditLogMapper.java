package com.example.boilerplate.audit.mapper;

import com.example.boilerplate.audit.dto.AuditLogResponse;
import com.example.boilerplate.audit.entity.AuditLog;
import com.example.boilerplate.common.mapper.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public interface AuditLogMapper {

    AuditLogResponse toResponse(AuditLog auditLog);
}
