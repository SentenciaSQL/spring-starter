package com.example.boilerplate.audit.service;

public interface AuditService {

    void record(AuditEvent event);
}
