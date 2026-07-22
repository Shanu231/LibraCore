package com.libracore.service.impl;

import com.libracore.dao.AuditLogDAO;
import com.libracore.model.AuditLog;
import com.libracore.model.User;
import com.libracore.service.AuditService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Implementation of AuditService.
 */
public final class AuditServiceImpl implements AuditService {

    private static final Logger logger = LogManager.getLogger(AuditServiceImpl.class);
    private final AuditLogDAO auditLogDAO;

    /**
     * Constructs the AuditServiceImpl.
     *
     * @param auditLogDAO the injected data access object.
     */
    public AuditServiceImpl(AuditLogDAO auditLogDAO) {
        this.auditLogDAO = Objects.requireNonNull(auditLogDAO, "AuditLogDAO must not be null.");
    }

    @Override
    public void log(User user, String action, String details) {
        logger.debug("Logging audit event - User: {}, Action: {}, Details: {}", 
                user != null ? user.getUsername() : "system", action, details);
        try {
            AuditLog logEntry = new AuditLog.Builder()
                    .user(user)
                    .action(action)
                    .details(details)
                    .createdAt(LocalDateTime.now())
                    .build();
            auditLogDAO.save(logEntry);
        } catch (Exception e) {
            logger.error("Failed to write system audit log: action={}", action, e);
            // We do not rethrow to prevent auditing failures from crashing core business processes.
        }
    }

    @Override
    public List<AuditLog> getLatestLogs(int limit) {
        logger.debug("Requesting latest {} audit logs.", limit);
        return auditLogDAO.findLatestLogs(limit);
    }
}
