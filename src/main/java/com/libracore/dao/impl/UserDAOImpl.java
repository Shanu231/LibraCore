package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.UserDAO;
import com.libracore.exception.DatabaseException;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of UserDAO.
 */
public final class UserDAOImpl extends AbstractJdbcDAO implements UserDAO {

    private static final Logger logger = LogManager.getLogger(UserDAOImpl.class);

    private static final String SELECT_BASE = 
            "SELECT id, full_name, username, password_hash, email, role, status, created_at FROM users";

    private static final String INSERT_SQL = 
            "INSERT INTO users (full_name, username, password_hash, email, role, status, created_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE users SET full_name = ?, username = ?, password_hash = ?, email = ?, role = ?, status = ? " +
            "WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM users WHERE id = ?";

    @Override
    public User save(User entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL insert: {}", INSERT_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, entity.getFullName());
            ps.setString(2, entity.getUsername());
            ps.setString(3, entity.getPasswordHash());
            ps.setString(4, entity.getEmail());
            ps.setString(5, entity.getRole().name());
            ps.setString(6, entity.getStatus());
            ps.setTimestamp(7, Timestamp.valueOf(entity.getCreatedAt()));
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                User saved = new User.Builder()
                        .id(rs.getLong(1))
                        .fullName(entity.getFullName())
                        .username(entity.getUsername())
                        .passwordHash(entity.getPasswordHash())
                        .email(entity.getEmail())
                        .role(entity.getRole())
                        .status(entity.getStatus())
                        .createdAt(entity.getCreatedAt())
                        .build();
                logger.info("User record saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save User: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert User record", e);
            throw new DatabaseException("Database error during User insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<User> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = SELECT_BASE + " WHERE id = ?";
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
            logger.error("Failed to query User by ID: {}", id, e);
            throw new DatabaseException("Database error during User query by ID", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<User> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", SELECT_BASE);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(SELECT_BASE);
            rs = ps.executeQuery();
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(mapRow(rs));
            }
            return users;
        } catch (SQLException e) {
            logger.error("Failed to retrieve all users", e);
            throw new DatabaseException("Database error loading user collection", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public User update(User entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setString(1, entity.getFullName());
            ps.setString(2, entity.getUsername());
            ps.setString(3, entity.getPasswordHash());
            ps.setString(4, entity.getEmail());
            ps.setString(5, entity.getRole().name());
            ps.setString(6, entity.getStatus());
            ps.setLong(7, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating User failed: no rows affected.");
            }
            logger.info("User record updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update User record ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error updating User record", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User update execution time: {} ms", System.currentTimeMillis() - start);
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
            logger.info("User record deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete User record ID: {}", id, e);
            throw new DatabaseException("Database error deleting User record", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<User> findByUsername(String username) {
        long start = System.currentTimeMillis();
        String sql = SELECT_BASE + " WHERE username = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to query User by username: {}", username, e);
            throw new DatabaseException("Database error during User lookup by username", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User findByUsername execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        long start = System.currentTimeMillis();
        String sql = SELECT_BASE + " WHERE email = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, email);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to query User by email: {}", email, e);
            throw new DatabaseException("Database error during User lookup by email", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("User findByEmail execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User.Builder()
                .id(rs.getLong("id"))
                .fullName(rs.getString("full_name"))
                .username(rs.getString("username"))
                .passwordHash(rs.getString("password_hash"))
                .email(rs.getString("email"))
                .role(Role.valueOf(rs.getString("role")))
                .status(rs.getString("status"))
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .build();
    }
}
