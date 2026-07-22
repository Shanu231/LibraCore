package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.BorrowTransactionDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Book;
import com.libracore.model.BorrowTransaction;
import com.libracore.model.Category;
import com.libracore.model.Role;
import com.libracore.model.TransactionStatus;
import com.libracore.model.User;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of BorrowTransactionDAO.
 */
public final class BorrowTransactionDAOImpl extends AbstractJdbcDAO implements BorrowTransactionDAO {

    private static final Logger logger = LogManager.getLogger(BorrowTransactionDAOImpl.class);

    private static final String BASE_SELECT = 
            "SELECT bt.id, bt.borrow_date, bt.due_date, bt.return_date, bt.status, bt.renewal_count, " +
            "u.id AS user_id, u.full_name AS user_fullname, u.username AS user_username, u.password_hash AS user_hash, u.email AS user_email, u.role AS user_role, u.status AS user_status, u.created_at AS user_created_at, " +
            "b.id AS book_id, b.title AS book_title, b.isbn AS book_isbn, b.author AS book_author, b.publisher AS book_publisher, b.publication_year AS book_year, b.total_copies AS book_total, b.available_copies AS book_available, b.created_at AS book_created_at, " +
            "c.id AS category_id, c.name AS category_name, c.description AS category_desc " +
            "FROM borrow_transactions bt " +
            "JOIN users u ON bt.user_id = u.id " +
            "JOIN books b ON bt.book_id = b.id " +
            "JOIN categories c ON b.category_id = c.id";

    private static final String INSERT_SQL = 
            "INSERT INTO borrow_transactions (user_id, book_id, borrow_date, due_date, return_date, status, renewal_count) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE borrow_transactions SET user_id = ?, book_id = ?, borrow_date = ?, due_date = ?, return_date = ?, status = ?, renewal_count = ? " +
            "WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM borrow_transactions WHERE id = ?";

    @Override
    public BorrowTransaction save(BorrowTransaction entity) {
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
            ps.setDate(3, Date.valueOf(entity.getBorrowDate()));
            ps.setDate(4, Date.valueOf(entity.getDueDate()));
            ps.setDate(5, entity.getReturnDate() != null ? Date.valueOf(entity.getReturnDate()) : null);
            ps.setString(6, entity.getStatus().name());
            ps.setInt(7, entity.getRenewalCount());
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                BorrowTransaction saved = new BorrowTransaction.Builder()
                        .id(rs.getLong(1))
                        .user(entity.getUser())
                        .book(entity.getBook())
                        .borrowDate(entity.getBorrowDate())
                        .dueDate(entity.getDueDate())
                        .returnDate(entity.getReturnDate())
                        .status(entity.getStatus())
                        .renewalCount(entity.getRenewalCount())
                        .build();
                logger.info("BorrowTransaction saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save BorrowTransaction: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert BorrowTransaction record", e);
            throw new DatabaseException("Database error during BorrowTransaction insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<BorrowTransaction> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE bt.id = ?";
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
            logger.error("Failed to query BorrowTransaction by ID: {}", id, e);
            throw new DatabaseException("Database error during BorrowTransaction lookup", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<BorrowTransaction> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", BASE_SELECT);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(BASE_SELECT);
            rs = ps.executeQuery();
            List<BorrowTransaction> transactions = new ArrayList<>();
            while (rs.next()) {
                transactions.add(mapRow(rs));
            }
            return transactions;
        } catch (SQLException e) {
            logger.error("Failed to load borrow transactions", e);
            throw new DatabaseException("Database error loading borrow transaction collection", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public BorrowTransaction update(BorrowTransaction entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setLong(1, entity.getUser().getId());
            ps.setLong(2, entity.getBook().getId());
            ps.setDate(3, Date.valueOf(entity.getBorrowDate()));
            ps.setDate(4, Date.valueOf(entity.getDueDate()));
            ps.setDate(5, entity.getReturnDate() != null ? Date.valueOf(entity.getReturnDate()) : null);
            ps.setString(6, entity.getStatus().name());
            ps.setInt(7, entity.getRenewalCount());
            ps.setLong(8, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating BorrowTransaction failed: no rows affected.");
            }
            logger.info("BorrowTransaction record updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update BorrowTransaction record ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error during BorrowTransaction update", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction update execution time: {} ms", System.currentTimeMillis() - start);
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
            logger.info("BorrowTransaction deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete BorrowTransaction record ID: {}", id, e);
            throw new DatabaseException("Database error deleting BorrowTransaction record", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<BorrowTransaction> findActiveByUserId(Long userId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE bt.user_id = ? AND bt.return_date IS NULL";
        logger.debug("Executing SQL query: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            List<BorrowTransaction> active = new ArrayList<>();
            while (rs.next()) {
                active.add(mapRow(rs));
            }
            return active;
        } catch (SQLException e) {
            logger.error("Failed to query active loans for User ID: {}", userId, e);
            throw new DatabaseException("Database error querying active borrow transactions", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction findActiveByUserId execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<BorrowTransaction> findOverdueTransactions() {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE bt.status = 'OVERDUE' OR (bt.return_date IS NULL AND bt.due_date < CURRENT_DATE())";
        logger.debug("Executing SQL query: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            List<BorrowTransaction> overdue = new ArrayList<>();
            while (rs.next()) {
                overdue.add(mapRow(rs));
            }
            return overdue;
        } catch (SQLException e) {
            logger.error("Failed to query overdue loans", e);
            throw new DatabaseException("Database error querying overdue borrow transactions", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("BorrowTransaction findOverdueTransactions execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private BorrowTransaction mapRow(ResultSet rs) throws SQLException {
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

        Date retDate = rs.getDate("return_date");

        return new BorrowTransaction.Builder()
                .id(rs.getLong("id"))
                .user(user)
                .book(book)
                .borrowDate(rs.getDate("borrow_date").toLocalDate())
                .dueDate(rs.getDate("due_date").toLocalDate())
                .returnDate(retDate != null ? retDate.toLocalDate() : null)
                .status(TransactionStatus.valueOf(rs.getString("status")))
                .renewalCount(rs.getInt("renewal_count"))
                .build();
    }
}
