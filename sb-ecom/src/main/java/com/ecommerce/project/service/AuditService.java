package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.model.AuditLog;
import com.ecommerce.project.repositories.AuditLogRepository;
import com.ecommerce.project.security.RequestIdFilter;
import com.ecommerce.project.security.services.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AppClock appClock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordNewTx(String action, String targetType, String targetId, String outcome, String details) {
        saveEntry(action, targetType, targetId, outcome, details);
    }

    public void record(String action, String targetType, String targetId, String outcome, String details) {
        saveEntry(action, targetType, targetId, outcome, details);
    }

    private void saveEntry(String action, String targetType, String targetId, String outcome, String details) {
        AuditLog entry = new AuditLog();
        entry.setRequestId(RequestIdFilter.resolveRequestId(null));
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl principal) {
            entry.setActorUserId(principal.getId());
            entry.setActorUsername(principal.getUsername());
            entry.setActorRole(principal.getPrimaryRole());
        } else {
            entry.setActorUsername("SYSTEM_OR_GATEWAY");
            entry.setActorRole("SYSTEM");
        }
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setOutcome(outcome);
        entry.setDetails(details != null && details.length() > 490 ? details.substring(0, 490) : details);
        entry.setCreatedAt(appClock.now());
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> listLogs(Pageable pageable) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
