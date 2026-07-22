package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.CategoryDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Category;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of CategoryDAO.
 */
public final class CategoryDAOImpl extends AbstractJdbcDAO implements CategoryDAO {

    private static final Logger logger = LogManager.getLogger(CategoryDAOImpl.class);

    private static final String INSERT_SQL = "INSERT INTO categories (name, description) VALUES (?, ?)";
    private static final String FIND_BY_ID_SQL = "SELECT id, name, description FROM categories WHERE id = ?";
    private static final String FIND_ALL_SQL = "SELECT id, name, description FROM categories";
    private static final String UPDATE_SQL = "UPDATE categories SET name = ?, description = ? WHERE id = ?";
    private static final String DELETE_SQL = "DELETE FROM categories WHERE id = ?";
    private static final String FIND_BY_NAME_SQL = "SELECT id, name, description FROM categories WHERE name = ?";

    @Override
    public Category save(Category entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL insert query: {}", INSERT_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, entity.getName());
            ps.setString(2, entity.getDescription());
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                Category saved = new Category.Builder()
                        .id(rs.getInt(1))
                        .name(entity.getName())
                        .description(entity.getDescription())
                        .build();
                logger.info("Category saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save Category: No generated ID returned.");
        } catch (SQLException e) {
            logger.error("Failed to execute SQL Category insert", e);
            throw new DatabaseException("Database execution error while inserting Category", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Category save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<Category> findById(Integer id) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select query: {}", FIND_BY_ID_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(FIND_BY_ID_SQL);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                Category category = mapRow(rs);
                return Optional.of(category);
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to retrieve Category by ID: {}", id, e);
            throw new DatabaseException("Database error during Category retrieval", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Category findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Category> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select query: {}", FIND_ALL_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(FIND_ALL_SQL);
            rs = ps.executeQuery();
            List<Category> categories = new ArrayList<>();
            while (rs.next()) {
                categories.add(mapRow(rs));
            }
            return categories;
        } catch (SQLException e) {
            logger.error("Failed to list all categories", e);
            throw new DatabaseException("Database error listing categories", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Category findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Category update(Category entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update query: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setString(1, entity.getName());
            ps.setString(2, entity.getDescription());
            ps.setInt(3, entity.getId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating Category failed: no rows affected.");
            }
            logger.info("Category updated successfully with ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update Category ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error updating Category", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Category update execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public void deleteById(Integer id) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL delete query: {}", DELETE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(DELETE_SQL);
            ps.setInt(1, id);
            ps.executeUpdate();
            logger.info("Category deleted successfully with ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete Category ID: {}", id, e);
            throw new DatabaseException("Database error deleting Category", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Category deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<Category> findByName(String name) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select query: {}", FIND_BY_NAME_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(FIND_BY_NAME_SQL);
            ps.setString(1, name);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to retrieve Category by name: {}", name, e);
            throw new DatabaseException("Database error searching Category by name", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Category findByName execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category.Builder()
                .id(rs.getInt("id"))
                .name(rs.getString("name"))
                .description(rs.getString("description"))
                .build();
    }
}
