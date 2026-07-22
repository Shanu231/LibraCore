package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.FinePaymentDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Book;
import com.libracore.model.BorrowTransaction;
import com.libracore.model.Category;
import com.libracore.model.FinePayment;
import com.libracore.model.PaymentStatus;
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
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of FinePaymentDAO.
 */
public final class FinePaymentDAOImpl extends AbstractJdbcDAO implements FinePaymentDAO {

    private static final Logger logger = LogManager.getLogger(FinePaymentDAOImpl.class);

    private static final String BASE_SELECT = 
            "SELECT fp.id, fp.fine_amount, fp.paid_amount, fp.payment_status, fp.paid_at, " +
            "bt.id AS bt_id, bt.borrow_date AS bt_borrow, bt.due_date AS bt_due, bt.return_date AS bt_return, bt.status AS bt_status, bt.renewal_count AS bt_renew, " +
            "u.id AS user_id, u.full_name AS user_fullname, u.username AS user_username, u.password_hash AS user_hash, u.email AS user_email, u.role AS user_role, u.status AS user_status, u.created_at AS user_created_at, " +
            "b.id AS book_id, b.title AS book_title, b.isbn AS book_isbn, b.author AS book_author, b.publisher AS book_publisher, b.publication_year AS book_year, b.total_copies AS book_total, b.available_copies AS book_available, b.created_at AS book_created_at, " +
            "c.id AS category_id, c.name AS category_name, c.description AS category_desc " +
            "FROM fine_payments fp " +
            "JOIN borrow_transactions bt ON fp.transaction_id = bt.id " +
            "JOIN users u ON bt.user_id = u.id " +
            "JOIN books b ON bt.book_id = b.id " +
            "JOIN categories c ON b.category_id = c.id";

    private static final String INSERT_SQL = 
            "INSERT INTO fine_payments (transaction_id, fine_amount, paid_amount, payment_status, paid_at) " +
            "VALUES (?, ?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE fine_payments SET transaction_id = ?, fine_amount = ?, paid_amount = ?, payment_status = ?, paid_at = ? " +
            "WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM fine_payments WHERE id = ?";

    @Override
    public FinePayment save(FinePayment entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL insert: {}", INSERT_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, entity.getBorrowTransaction().getId());
            ps.setBigDecimal(2, entity.getFineAmount());
            ps.setBigDecimal(3, entity.getPaidAmount());
            ps.setString(4, entity.getPaymentStatus().name());
            ps.setTimestamp(5, entity.getPaidAt() != null ? Timestamp.valueOf(entity.getPaidAt()) : null);
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                FinePayment saved = new FinePayment.Builder()
                        .id(rs.getLong(1))
                        .borrowTransaction(entity.getBorrowTransaction())
                        .fineAmount(entity.getFineAmount())
                        .paidAmount(entity.getPaidAmount())
                        .paymentStatus(entity.getPaymentStatus())
                        .paidAt(entity.getPaidAt())
                        .build();
                logger.info("FinePayment saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save FinePayment: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert FinePayment record", e);
            throw new DatabaseException("Database error during FinePayment insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<FinePayment> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE fp.id = ?";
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
            logger.error("Failed to query FinePayment by ID: {}", id, e);
            throw new DatabaseException("Database error during FinePayment lookup", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<FinePayment> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", BASE_SELECT);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(BASE_SELECT);
            rs = ps.executeQuery();
            List<FinePayment> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            logger.error("Failed to load fine payments list", e);
            throw new DatabaseException("Database error loading fine payments", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public FinePayment update(FinePayment entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setLong(1, entity.getBorrowTransaction().getId());
            ps.setBigDecimal(2, entity.getFineAmount());
            ps.setBigDecimal(3, entity.getPaidAmount());
            ps.setString(4, entity.getPaymentStatus().name());
            ps.setTimestamp(5, entity.getPaidAt() != null ? Timestamp.valueOf(entity.getPaidAt()) : null);
            ps.setLong(6, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating FinePayment failed: no rows affected.");
            }
            logger.info("FinePayment record updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update FinePayment record ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error during FinePayment update", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment update execution time: {} ms", System.currentTimeMillis() - start);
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
            logger.info("FinePayment deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete FinePayment record ID: {}", id, e);
            throw new DatabaseException("Database error deleting FinePayment record", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<FinePayment> findByTransactionId(Long transactionId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE fp.transaction_id = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, transactionId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to query FinePayment by transaction ID: {}", transactionId, e);
            throw new DatabaseException("Database error looking up FinePayment by borrow transaction ID", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment findByTransactionId execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<FinePayment> findUnpaidFinesByUserId(Long userId) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE bt.user_id = ? AND fp.payment_status <> 'PAID'";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, userId);
            rs = ps.executeQuery();
            List<FinePayment> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            logger.error("Failed to list outstanding fine balances for User ID: {}", userId, e);
            throw new DatabaseException("Database error listing outstanding user fine payments", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("FinePayment findUnpaidFinesByUserId execution time: {} ms", System.currentTimeMillis() - start);
        }
    }


    private FinePayment mapRow(ResultSet rs) throws SQLException {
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

        Date retDate = rs.getDate("bt_return");
        BorrowTransaction transaction = new BorrowTransaction.Builder()
                .id(rs.getLong("bt_id"))
                .user(user)
                .book(book)
                .borrowDate(rs.getDate("bt_borrow").toLocalDate())
                .dueDate(rs.getDate("bt_due").toLocalDate())
                .returnDate(retDate != null ? retDate.toLocalDate() : null)
                .status(TransactionStatus.valueOf(rs.getString("bt_status")))
                .renewalCount(rs.getInt("bt_renew"))
                .build();

        Timestamp paidAtTs = rs.getTimestamp("paid_at");

        return new FinePayment.Builder()
                .id(rs.getLong("id"))
                .borrowTransaction(transaction)
                .fineAmount(rs.getBigDecimal("fine_amount"))
                .paidAmount(rs.getBigDecimal("paid_amount"))
                .paymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")))
                .paidAt(paidAtTs != null ? paidAtTs.toLocalDateTime() : null)
                .build();
    }
}
