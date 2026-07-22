package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a system audit entry.
 */
public final class AuditLog {
    private final Long id;
    private final User user; // Can be null if triggered by anonymous or system tasks
    private final String action;
    private final String details;
    private final LocalDateTime createdAt;

    private AuditLog(Builder builder) {
        this.id = builder.id;
        this.user = builder.user;
        this.action = builder.action;
        this.details = builder.details;
        this.createdAt = builder.createdAt;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AuditLog auditLog = (AuditLog) o;
        return Objects.equals(id, auditLog.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "AuditLog{" +
                "id=" + id +
                ", user=" + (user != null ? user.getUsername() : "system") +
                ", action='" + action + '\'' +
                ", details='" + details + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }

    /**
     * Builder for the AuditLog entity.
     */
    public static class Builder {
        private Long id;
        private User user;
        private String action;
        private String details;
        private LocalDateTime createdAt = LocalDateTime.now();

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder user(User user) {
            this.user = user;
            return this;
        }

        public Builder action(String action) {
            this.action = action;
            return this;
        }

        public Builder details(String details) {
            this.details = details;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        /**
         * Validates fields and constructs an AuditLog entity.
         *
         * @return an AuditLog entity.
         * @throws ValidationException if validations fail.
         */
        public AuditLog build() {
            validate();
            return new AuditLog(this);
        }

        private void validate() {
            if (action == null || action.trim().isEmpty()) {
                throw new ValidationException("Audit action cannot be null or empty.");
            }
            if (details == null || details.trim().isEmpty()) {
                throw new ValidationException("Audit details cannot be null or empty.");
            }
            if (createdAt == null) {
                throw new ValidationException("Audit log timestamp cannot be null.");
            }
        }
    }
}
