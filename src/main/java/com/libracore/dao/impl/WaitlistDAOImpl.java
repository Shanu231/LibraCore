package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.WaitlistDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Book;
import com.libracore.model.Category;
import com.libracore.model.Role;
import com.libracore.model.User;
import com.libracore.model.WaitlistEntry;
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
 * JDBC implementation of WaitlistDAO.
 */
public final class WaitlistDAOImpl extends AbstractJdbcDAO implements WaitlistDAO {

    private static final Logger logger = LogManager.getLogger(WaitlistDAOImpl.class);

    private static final String BASE_SELECT = 
            "SELECT w.id, w.queue_position, w.joined_at, " +
            "u.id AS user_id, u.full_name AS user_fullname, u.username AS user_username, u.password_hash AS user_hash, u.email AS user_email, u.role AS user_role, u.status AS user_status, u.created_at AS user_created_at, " +
            "b.id AS book_id, b.title AS book_title, b.isbn AS book_isbn, b.author AS book_author, b.publisher AS book_publisher, b.publication_year AS book_year, b.total_copies AS book_total, b.available_copies AS book_available, b.created_at AS book_created_at, " +
            "c.id AS category_id, c.name AS category_name, c.description AS category_desc " +
            "FROM waitlist w " +
            "JOIN users u ON w.user_id = u.id " +
            "JOIN books b ON w.book_id = b.id " +
            "JOIN categories c ON b.category_id = c.id";

    private static final String INSERT_SQL = 
            "INSERT INTO waitlist (user_id, book_id, queue_position, joined_at) VALUES (?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE waitlist SET user_id = ?, book_id = ?, queue_position = ?, joined_at = ? WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM waitlist WHERE id = ?";

    @Override
    public WaitlistEntry save(WaitlistEntry entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL insert: {}", INSERT_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, entity.getUser().getId());
            ps.setLong(2, entity.getBook().getId());
            ps.setInt(3, entity.getQueuePosition());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getJoinedAt()));
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                WaitlistEntry saved = new WaitlistEntry.Builder()
                        .id(rs.getLong(1))
                        .user(entity.getUser())
                        .book(entity.getBook())
                        .queuePosition(entity.getQueuePosition())
                        .joinedAt(entity.getJoinedAt())
                        .build();
                logger.info("WaitlistEntry saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save WaitlistEntry: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert WaitlistEntry record", e);
            throw new DatabaseException("Database error during WaitlistEntry insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<WaitlistEntry> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE w.id = ?";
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
            logger.error("Failed to query WaitlistEntry by ID: {}", id, e);
            throw new DatabaseException("Database error during WaitlistEntry query", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<WaitlistEntry> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", BASE_SELECT);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(BASE_SELECT);
            rs = ps.executeQuery();
            List<WaitlistEntry> entries = new ArrayList<>();
            while (rs.next()) {
                entries.add(mapRow(rs));
            }
            return entries;
        } catch (SQLException e) {
            logger.error("Failed to load waitlist", e);
            throw new DatabaseException("Database error loading waitlist entries", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public WaitlistEntry update(WaitlistEntry entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setLong(1, entity.getUser().getId());
            ps.setLong(2, entity.getBook().getId());
            ps.setInt(3, entity.getQueuePosition());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getJoinedAt()));
            ps.setLong(5, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating WaitlistEntry failed: no rows affected.");
            }
            logger.info("WaitlistEntry updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update WaitlistEntry ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error during WaitlistEntry update", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist update execution time: {} ms", System.currentTimeMillis() - start);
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
            logger.info("WaitlistEntry record deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete WaitlistEntry record ID: {}", id, e);
            throw new DatabaseException("Database error deleting WaitlistEntry", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<WaitlistEntry> findByBookId(Long bookId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE w.book_id = ? ORDER BY w.queue_position ASC";
        logger.debug("Executing SQL query: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, bookId);
            rs = ps.executeQuery();
            List<WaitlistEntry> entries = new ArrayList<>();
            while (rs.next()) {
                entries.add(mapRow(rs));
            }
            return entries;
        } catch (SQLException e) {
            logger.error("Failed to query waitlist for Book ID: {}", bookId, e);
            throw new DatabaseException("Database error loading book waitlist entries", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist findByBookId execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<WaitlistEntry> findByUserAndBook(Long userId, Long bookId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE w.user_id = ? AND w.book_id = ?";
        logger.debug("Executing SQL query: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            ps.setLong(2, bookId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to locate user waitlist entry: user={}, book={}", userId, bookId, e);
            throw new DatabaseException("Database error finding waitlist entry by user and book", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist findByUserAndBook execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public int getNextQueuePosition(Long bookId) {
        long start = System.currentTimeMillis();
        String sql = "SELECT COALESCE(MAX(queue_position), 0) + 1 FROM waitlist WHERE book_id = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, bookId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 1;
        } catch (SQLException e) {
            logger.error("Failed to query next queue position for Book ID: {}", bookId, e);
            throw new DatabaseException("Database error calculating next waitlist queue position", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist getNextQueuePosition execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public void removeUserFromWaitlist(Long userId, Long bookId) {
        long start = System.currentTimeMillis();
        Connection conn = null;
        PreparedStatement deletePs = null;
        try {
            conn = getConnection();
            
            // 1. Locate the entry being removed to read its queue position
            Optional<WaitlistEntry> targetOpt = findByUserAndBook(userId, bookId);
            if (!targetOpt.isPresent()) {
                logger.warn("Waitlist removal requested, but no entry found for user={} and book={}", userId, bookId);
                return;
            }
            int targetPos = targetOpt.get().getQueuePosition();

            // 2. Perform the deletion
            deletePs = conn.prepareStatement("DELETE FROM waitlist WHERE user_id = ? AND book_id = ?");
            deletePs.setLong(1, userId);
            deletePs.setLong(2, bookId);
            deletePs.executeUpdate();

            // 3. Shift subsequent entries to avoid queue gaps
            List<WaitlistEntry> remaining = findByBookId(bookId);
            List<WaitlistEntry> toUpdate = new ArrayList<>();
            for (WaitlistEntry entry : remaining) {
                if (entry.getQueuePosition() > targetPos) {
                    WaitlistEntry updated = new WaitlistEntry.Builder()
                            .id(entry.getId())
                            .user(entry.getUser())
                            .book(entry.getBook())
                            .queuePosition(entry.getQueuePosition() - 1)
                            .joinedAt(entry.getJoinedAt())
                            .build();
                    toUpdate.add(updated);
                }
            }
            
            // Execute batch update if there are subsequent queue shifts
            if (!toUpdate.isEmpty()) {
                logger.info("Triggering batch update for waitlist queue shifts. Records count: {}", toUpdate.size());
                updateQueuePositions(toUpdate);
            }
        } catch (SQLException e) {
            logger.error("Failed to complete waitlist entry removal process", e);
            throw new DatabaseException("Database error removing waitlist entry", e);
        } finally {
            closeStatement(deletePs);
            closeConnection(conn);
            logger.debug("Waitlist removeUserFromWaitlist execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public void updateQueuePositions(List<WaitlistEntry> entries) {
        long start = System.currentTimeMillis();
        String sql = "UPDATE waitlist SET queue_position = ? WHERE id = ?";
        logger.debug("Executing SQL batch update: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            for (WaitlistEntry entry : entries) {
                ps.setInt(1, entry.getQueuePosition());
                ps.setLong(2, entry.getId());
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            logger.info("Batch update completed. Affected records: {}", results.length);
        } catch (SQLException e) {
            logger.error("Failed to complete batch update of queue positions", e);
            throw new DatabaseException("Database error during batch update of waitlist entries", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Waitlist batch updateQueuePositions execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private WaitlistEntry mapRow(ResultSet rs) throws SQLException {
        Category category = new Category.Builder()
                .id(rs.getInt("category_id"))
                .name(rs.getString("category_name"))
                .description(rs.getString("category_desc"))
                .build();

        Book book = new Book.Builder()
                .id(rs.getLong("book_id"))
                .title(rs.getString("book_title"))
                .isbn(rs.getString("book_isbn"))
                .author(rs.getString("book_author"))
                .publisher(rs.getString("book_publisher"))
                .publicationYear(rs.getInt("book_year"))
                .totalCopies(rs.getInt("book_total"))
                .availableCopies(rs.getInt("book_available"))
                .category(category)
                .createdAt(rs.getTimestamp("book_created_at").toLocalDateTime())
                .build();

        User user = new User.Builder()
                .id(rs.getLong("user_id"))
                .fullName(rs.getString("user_fullname"))
                .username(rs.getString("user_username"))
                .passwordHash(rs.getString("user_hash"))
                .email(rs.getString("user_email"))
                .role(Role.valueOf(rs.getString("user_role")))
                .status(rs.getString("user_status"))
                .createdAt(rs.getTimestamp("user_created_at").toLocalDateTime())
                .build();

        return new WaitlistEntry.Builder()
                .id(rs.getLong("id"))
                .user(user)
                .book(book)
                .queuePosition(rs.getInt("queue_position"))
                .joinedAt(rs.getTimestamp("joined_at").toLocalDateTime())
                .build();
    }
}
