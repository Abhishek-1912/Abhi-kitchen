package com.abhikitchen.common.audit.service;

import com.abhikitchen.common.audit.domain.AuditLog;
import com.abhikitchen.common.audit.repository.AuditLogRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Records security-relevant actions (PRD 17.1). Never pass codes, passwords or tokens. */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(UUID actorId, String action, String entityType, UUID entityId) {
        AuditLog entry = new AuditLog();
        entry.setActorId(actorId);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        repository.save(entry);
    }
}
