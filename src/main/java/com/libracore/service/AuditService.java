package com.libracore.service;

import com.libracore.model.AuditLog;
import com.libracore.model.User;
import java.util.List;

/**
 * Service contract for auditing operations.
 */
public interface AuditService {

    /**
     * Persists an audit entry logging a user or system action.
     *
     * @param user the user executing the action (can be null for system tasks).
     * @param action the descriptor keyword of the action.
     * @param details descriptive metadata context.
     */
    void log(User user, String action, String details);

    /**
     * Retrieves the latest audit log entries.
     *
     * @param limit maximum logs count.
     * @return a list of latest audit log entries.
     */
    List<AuditLog> getLatestLogs(int limit);
}
