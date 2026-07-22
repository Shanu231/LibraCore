package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.ReservationDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Book;
import com.libracore.model.Category;
import com.libracore.model.Reservation;
import com.libracore.model.ReservationStatus;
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
 * JDBC implementation of ReservationDAO.
 */
public final class ReservationDAOImpl extends AbstractJdbcDAO implements ReservationDAO {

    private static final Logger logger = LogManager.getLogger(ReservationDAOImpl.class);

    private static final String BASE_SELECT = 
            "SELECT r.id, r.reservation_date, r.expiry_date, r.status, " +
            "u.id AS user_id, u.full_name AS user_fullname, u.username AS user_username, u.password_hash AS user_hash, u.email AS user_email, u.role AS user_role, u.status AS user_status, u.created_at AS user_created_at, " +
            "b.id AS book_id, b.title AS book_title, b.isbn AS book_isbn, b.author AS book_author, b.publisher AS book_publisher, b.publication_year AS book_year, b.total_copies AS book_total, b.available_copies AS book_available, b.created_at AS book_created_at, " +
            "c.id AS category_id, c.name AS category_name, c.description AS category_desc " +
            "FROM reservations r " +
            "JOIN users u ON r.user_id = u.id " +
            "JOIN books b ON r.book_id = b.id " +
            "JOIN categories c ON b.category_id = c.id";

    private static final String INSERT_SQL = 
            "INSERT INTO reservations (user_id, book_id, reservation_date, expiry_date, status) " +
            "VALUES (?, ?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE reservations SET user_id = ?, book_id = ?, reservation_date = ?, expiry_date = ?, status = ? " +
            "WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM reservations WHERE id = ?";

    @Override
    public Reservation save(Reservation entity) {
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
            ps.setTimestamp(3, Timestamp.valueOf(entity.getReservationDate()));
            ps.setTimestamp(4, Timestamp.valueOf(entity.getExpiryDate()));
            ps.setString(5, entity.getStatus().name());
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                Reservation saved = new Reservation.Builder()
                        .id(rs.getLong(1))
                        .user(entity.getUser())
                        .book(entity.getBook())
                        .reservationDate(entity.getReservationDate())
                        .expiryDate(entity.getExpiryDate())
                        .status(entity.getStatus())
                        .build();
                logger.info("Reservation saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save Reservation: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert Reservation record", e);
            throw new DatabaseException("Database error during Reservation insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<Reservation> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE r.id = ?";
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
            logger.error("Failed to query Reservation by ID: {}", id, e);
            throw new DatabaseException("Database error during Reservation lookup", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Reservation> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", BASE_SELECT);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(BASE_SELECT);
            rs = ps.executeQuery();
            List<Reservation> reservations = new ArrayList<>();
            while (rs.next()) {
                reservations.add(mapRow(rs));
            }
            return reservations;
        } catch (SQLException e) {
            logger.error("Failed to query list of reservations", e);
            throw new DatabaseException("Database error loading reservations", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Reservation update(Reservation entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setLong(1, entity.getUser().getId());
            ps.setLong(2, entity.getBook().getId());
            ps.setTimestamp(3, Timestamp.valueOf(entity.getReservationDate()));
            ps.setTimestamp(4, Timestamp.valueOf(entity.getExpiryDate()));
            ps.setString(5, entity.getStatus().name());
            ps.setLong(6, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating Reservation failed: no rows affected.");
            }
            logger.info("Reservation record updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update Reservation record ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error during Reservation update", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation update execution time: {} ms", System.currentTimeMillis() - start);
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
            logger.info("Reservation deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete Reservation record ID: {}", id, e);
            throw new DatabaseException("Database error deleting Reservation record", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Reservation> findByUserId(Long userId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE r.user_id = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            List<Reservation> userRes = new ArrayList<>();
            while (rs.next()) {
                userRes.add(mapRow(rs));
            }
            return userRes;
        } catch (SQLException e) {
            logger.error("Failed to load reservations for User ID: {}", userId, e);
            throw new DatabaseException("Database error loading user reservations", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation findByUserId execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Reservation> findPendingByBookId(Long bookId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE r.book_id = ? AND r.status = 'PENDING'";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, bookId);
            rs = ps.executeQuery();
            List<Reservation> bookRes = new ArrayList<>();
            while (rs.next()) {
                bookRes.add(mapRow(rs));
            }
            return bookRes;
        } catch (SQLException e) {
            logger.error("Failed to query pending holds for Book ID: {}", bookId, e);
            throw new DatabaseException("Database error looking up pending holds", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation findPendingByBookId execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Reservation> findExpiredReservations() {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE r.status = 'PENDING' AND r.expiry_date < CURRENT_TIMESTAMP()";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            List<Reservation> expired = new ArrayList<>();
            while (rs.next()) {
                expired.add(mapRow(rs));
            }
            return expired;
        } catch (SQLException e) {
            logger.error("Failed to query expired holds", e);
            throw new DatabaseException("Database error querying expired hold entries", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Reservation findExpiredReservations execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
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

        return new Reservation.Builder()
                .id(rs.getLong("id"))
                .user(user)
                .book(book)
                .reservationDate(rs.getTimestamp("reservation_date").toLocalDateTime())
                .expiryDate(rs.getTimestamp("expiry_date").toLocalDateTime())
                .status(ReservationStatus.valueOf(rs.getString("status")))
                .build();
    }
}
