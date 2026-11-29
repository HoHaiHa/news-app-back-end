package com.newsapp.backend.service;

import com.newsapp.backend.domain.AuditLog;
import com.newsapp.backend.repository.AuditLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository logs;

    public AuditService(AuditLogRepository logs) { this.logs = logs; }

    @Transactional
    public void record(String action, String resourceType, Object resourceId, String details, String ipAddress) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        AuditLog entry = new AuditLog();
        entry.setActorEmail(auth == null ? "system" : auth.getName());
        entry.setAction(action);
        entry.setResourceType(resourceType);
        entry.setResourceId(resourceId == null ? null : resourceId.toString());
        entry.setDetails(details);
        entry.setIpAddress(ipAddress);
        logs.save(entry);
    }
}
