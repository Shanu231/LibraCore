package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.AuditLogDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.AuditLog;
import com.libracore.model.Role;
import com.libracore.model.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of AuditLogDAO.
 */
public final class AuditLogDAOImpl extends AbstractJdbcDAO implements AuditLogDAO {

    private static final Logger logger = LogManager.getLogger(AuditLogDAOImpl.class);

    private static final String BASE_SELECT = 
            "SELECT a.id, a.action, a.details, a.created_at, " +
            "u.id AS user_id, u.full_name AS user_fullname, u.username AS user_username, u.password_hash AS user_hash, u.email AS user_email, u.role AS user_role, u.status AS user_status, u.created_at AS user_created_at " +
            "FROM audit_logs a " +
            "LEFT JOIN users u ON a.user_id = u.id";

    private static final String INSERT_SQL = 
            "INSERT INTO audit_logs (user_id, action, details, created_at) VALUES (?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE audit_logs SET user_id = ?, action = ?, details = ?, created_at = ? WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM audit_logs WHERE id = ?";

    @Override
    public AuditLog save(AuditLog entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL insert: {}", INSERT_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            if (entity.getUser() != null) {
                ps.setLong(1, entity.getUser().getId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, entity.getAction());
            ps.setString(3, entity.getDetails());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getCreatedAt()));
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                AuditLog saved = new AuditLog.Builder()
                        .id(rs.getLong(1))
                        .user(entity.getUser())
                        .action(entity.getAction())
                        .details(entity.getDetails())
                        .createdAt(entity.getCreatedAt())
                        .build();
                logger.info("AuditLog saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save AuditLog: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert AuditLog record", e);
            throw new DatabaseException("Database error during AuditLog insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("AuditLog save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<AuditLog> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE a.id = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to query AuditLog by ID: {}", id, e);
            throw new DatabaseException("Database error during AuditLog lookup", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("AuditLog findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<AuditLog> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", BASE_SELECT);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(BASE_SELECT);
            rs = ps.executeQuery();
            List<AuditLog> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            logger.error("Failed to query audit logs list", e);
            throw new DatabaseException("Database error loading audit logs collection", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("AuditLog findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public AuditLog update(AuditLog entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            if (entity.getUser() != null) {
                ps.setLong(1, entity.getUser().getId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, entity.getAction());
            ps.setString(3, entity.getDetails());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getCreatedAt()));
            ps.setLong(5, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating AuditLog failed: no rows affected.");
            }
            logger.info("AuditLog record updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update AuditLog record ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error during AuditLog update", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("AuditLog update execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public void deleteById(Long id) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL delete: {}", DELETE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(DELETE_SQL);
            ps.setLong(1, id);
            ps.executeUpdate();
            logger.info("AuditLog deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete AuditLog record ID: {}", id, e);
            throw new DatabaseException("Database error deleting AuditLog record", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("AuditLog deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<AuditLog> findLatestLogs(int limit) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " ORDER BY a.created_at DESC LIMIT ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limit);
            rs = ps.executeQuery();
            List<AuditLog> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            logger.error("Failed to query latest audit logs limit: {}", limit, e);
            throw new DatabaseException("Database error looking up latest audit logs", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("AuditLog findLatestLogs execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private AuditLog mapRow(ResultSet rs) throws SQLException {
        User user = null;
        long userId = rs.getLong("user_id");
        if (!rs.wasNull()) {
            user = new User.Builder()
                    .id(userId)
                    .fullName(rs.getString("user_fullname"))
                    .username(rs.getString("user_username"))
                    .passwordHash(rs.getString("user_hash"))
                    .email(rs.getString("user_email"))
                    .role(Role.valueOf(rs.getString("user_role")))
                    .status(rs.getString("user_status"))
                    .createdAt(rs.getTimestamp("user_created_at").toLocalDateTime())
                    .build();
        }

        return new AuditLog.Builder()
                .id(rs.getLong("id"))
                .user(user)
                .action(rs.getString("action"))
                .details(rs.getString("details"))
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .build();
    }
}
