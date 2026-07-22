package com.libracore.dao;

import com.libracore.model.AuditLog;
import java.util.List;

/**
 * Data Access Object interface for AuditLog entity.
 */
public interface AuditLogDAO extends GenericDAO<AuditLog, Long> {

    /**
     * Retrieves the latest system logs.
     *
     * @param limit maximum record count.
     * @return a list of latest audit logs.
     */
    List<AuditLog> findLatestLogs(int limit);
}
