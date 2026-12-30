package com.finflow.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    // Successful transfer: commits with the financial transaction.
    @Transactional(propagation = Propagation.REQUIRED)
    public void logSuccess(
            Long customerId,
            String action,
            String details
    ) {
        auditLogRepository.save(
                new AuditLog(customerId, action, details)
        );
    }

    // Failed transfer: commits independently.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logFailure(
            Long customerId,
            String action,
            String details
    ) {
        auditLogRepository.save(
                new AuditLog(customerId, action, details)
        );
    }
}