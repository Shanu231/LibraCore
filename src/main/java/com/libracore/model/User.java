package com.libracore.model;

import com.libracore.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a system user (Admin, Librarian, or Student).
 */
public final class User {
    private final Long id;
    private final String fullName;
    private final String username;
    private final String passwordHash;
    private final String email;
    private final Role role;
    private final String status; // ACTIVE or SUSPENDED
    private final LocalDateTime createdAt;

    private User(Builder builder) {
        this.id = builder.id;
        this.fullName = builder.fullName;
        this.username = builder.username;
        this.passwordHash = builder.passwordHash;
        this.email = builder.email;
        this.role = builder.role;
        this.status = builder.status;
        this.createdAt = builder.createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) &&
               Objects.equals(username, user.username) &&
               Objects.equals(email, user.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, username, email);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", fullName='" + fullName + '\'' +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }

    /**
     * Builder for the User entity.
     */
    public static class Builder {
        private Long id;
        private String fullName;
        private String username;
        private String passwordHash;
        private String email;
        private Role role = Role.STUDENT;
        private String status = "ACTIVE";
        private LocalDateTime createdAt = LocalDateTime.now();

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder fullName(String fullName) {
            this.fullName = fullName;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder passwordHash(String passwordHash) {
            this.passwordHash = passwordHash;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder role(Role role) {
            this.role = role;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        /**
         * Validates fields and constructs a User entity.
         *
         * @return a User entity.
         * @throws ValidationException if validations fail.
         */
        public User build() {
            validate();
            return new User(this);
        }

        private void validate() {
            if (username == null || username.trim().isEmpty()) {
                throw new ValidationException("Username cannot be null or empty.");
            }
            if (username.trim().length() < 3) {
                throw new ValidationException("Username must be at least 3 characters long.");
            }
            if (passwordHash == null || passwordHash.trim().isEmpty()) {
                throw new ValidationException("Password hash cannot be null or empty.");
            }
            if (email == null || email.trim().isEmpty()) {
                throw new ValidationException("Email cannot be null or empty.");
            }
            if (!email.contains("@") || !email.contains(".")) {
                throw new ValidationException("Email format is invalid.");
            }
            if (role == null) {
                throw new ValidationException("User role must be specified.");
            }
            if (status == null || (!status.equals("ACTIVE") && !status.equals("SUSPENDED"))) {
                throw new ValidationException("User status must be either ACTIVE or SUSPENDED.");
            }
        }
    }
}
