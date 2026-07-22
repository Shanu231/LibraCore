package com.libracore.dao.impl;

import com.libracore.dao.AbstractJdbcDAO;
import com.libracore.dao.BookDAO;
import com.libracore.exception.DatabaseException;
import com.libracore.model.Book;
import com.libracore.model.Category;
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
 * JDBC implementation of BookDAO.
 */
public final class BookDAOImpl extends AbstractJdbcDAO implements BookDAO {

    private static final Logger logger = LogManager.getLogger(BookDAOImpl.class);

    private static final String BASE_SELECT = 
            "SELECT b.id, b.title, b.isbn, b.author, b.publisher, b.publication_year, " +
            "b.total_copies, b.available_copies, b.created_at, " +
            "c.id AS category_id, c.name AS category_name, c.description AS category_desc " +
            "FROM books b JOIN categories c ON b.category_id = c.id";

    private static final String INSERT_SQL = 
            "INSERT INTO books (title, isbn, author, publisher, publication_year, total_copies, available_copies, category_id, created_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_SQL = 
            "UPDATE books SET title = ?, isbn = ?, author = ?, publisher = ?, publication_year = ?, total_copies = ?, available_copies = ?, category_id = ? " +
            "WHERE id = ?";

    private static final String DELETE_SQL = "DELETE FROM books WHERE id = ?";

    @Override
    public Book save(Book entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL insert: {}", INSERT_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, entity.getTitle());
            ps.setString(2, entity.getIsbn());
            ps.setString(3, entity.getAuthor());
            ps.setString(4, entity.getPublisher());
            ps.setInt(5, entity.getPublicationYear());
            ps.setInt(6, entity.getTotalCopies());
            ps.setInt(7, entity.getAvailableCopies());
            ps.setInt(8, entity.getCategory().getId());
            ps.setTimestamp(9, Timestamp.valueOf(entity.getCreatedAt()));
            ps.executeUpdate();

            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                Book saved = new Book.Builder()
                        .id(rs.getLong(1))
                        .title(entity.getTitle())
                        .isbn(entity.getIsbn())
                        .author(entity.getAuthor())
                        .publisher(entity.getPublisher())
                        .publicationYear(entity.getPublicationYear())
                        .totalCopies(entity.getTotalCopies())
                        .availableCopies(entity.getAvailableCopies())
                        .category(entity.getCategory())
                        .createdAt(entity.getCreatedAt())
                        .build();
                logger.info("Book saved successfully with ID: {}", saved.getId());
                return saved;
            }
            throw new DatabaseException("Failed to save Book: generated ID not returned.");
        } catch (SQLException e) {
            logger.error("Failed to insert Book record", e);
            throw new DatabaseException("Database error during Book insertion", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book save execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<Book> findById(Long id) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE b.id = ?";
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
            logger.error("Failed to query Book by ID: {}", id, e);
            throw new DatabaseException("Database error during Book lookup by ID", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book findById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Book> findAll() {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL select: {}", BASE_SELECT);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(BASE_SELECT);
            rs = ps.executeQuery();
            List<Book> books = new ArrayList<>();
            while (rs.next()) {
                books.add(mapRow(rs));
            }
            return books;
        } catch (SQLException e) {
            logger.error("Failed to query list of books", e);
            throw new DatabaseException("Database error loading book collection", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book findAll execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Book update(Book entity) {
        long start = System.currentTimeMillis();
        logger.debug("Executing SQL update: {}", UPDATE_SQL);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(UPDATE_SQL);
            ps.setString(1, entity.getTitle());
            ps.setString(2, entity.getIsbn());
            ps.setString(3, entity.getAuthor());
            ps.setString(4, entity.getPublisher());
            ps.setInt(5, entity.getPublicationYear());
            ps.setInt(6, entity.getTotalCopies());
            ps.setInt(7, entity.getAvailableCopies());
            ps.setInt(8, entity.getCategory().getId());
            ps.setLong(9, entity.getId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new DatabaseException("Updating book failed: no rows affected.");
            }
            logger.info("Book record updated successfully for ID: {}", entity.getId());
            return entity;
        } catch (SQLException e) {
            logger.error("Failed to update Book record ID: {}", entity.getId(), e);
            throw new DatabaseException("Database error during Book update execution", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book update execution time: {} ms", System.currentTimeMillis() - start);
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
            logger.info("Book deleted successfully for ID: {}", id);
        } catch (SQLException e) {
            logger.error("Failed to delete Book record ID: {}", id, e);
            throw new DatabaseException("Database error deleting Book", e);
        } finally {
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book deleteById execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        long start = System.currentTimeMillis();
        String sql = BASE_SELECT + " WHERE b.isbn = ?";
        logger.debug("Executing SQL select: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, isbn);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            logger.error("Failed to locate Book by ISBN: {}", isbn, e);
            throw new DatabaseException("Database error looking up Book by ISBN", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book findByIsbn execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public List<Book> searchBooks(String query, String categoryName, int offset, int limit, String sortBy, String sortOrder) {
        long start = System.currentTimeMillis();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (b.title LIKE ? OR b.author LIKE ? OR b.isbn LIKE ?)");
            String term = "%" + query.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }

        if (categoryName != null && !categoryName.trim().isEmpty()) {
            sql.append(" AND c.name = ?");
            params.add(categoryName.trim());
        }

        // Whitelisting sorting properties for dynamic SQL safety
        String cleanSortBy = "b.id";
        if ("title".equalsIgnoreCase(sortBy)) cleanSortBy = "b.title";
        else if ("author".equalsIgnoreCase(sortBy)) cleanSortBy = "b.author";
        else if ("isbn".equalsIgnoreCase(sortBy)) cleanSortBy = "b.isbn";
        else if ("publicationYear".equalsIgnoreCase(sortBy)) cleanSortBy = "b.publication_year";

        String cleanSortOrder = "ASC";
        if ("DESC".equalsIgnoreCase(sortOrder)) {
            cleanSortOrder = "DESC";
        }

        sql.append(" ORDER BY ").append(cleanSortBy).append(" ").append(cleanSortOrder);
        sql.append(" LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        logger.debug("Executing dynamic SQL search query: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            List<Book> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            logger.error("Failed to complete Book search operation", e);
            throw new DatabaseException("Database error during dynamic Book search", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book searchBooks execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    @Override
    public int countBooks(String query, String categoryName) {
        long start = System.currentTimeMillis();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM books b JOIN categories c ON b.category_id = c.id WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (b.title LIKE ? OR b.author LIKE ? OR b.isbn LIKE ?)");
            String term = "%" + query.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }

        if (categoryName != null && !categoryName.trim().isEmpty()) {
            sql.append(" AND c.name = ?");
            params.add(categoryName.trim());
        }

        logger.debug("Executing dynamic SQL count query: {}", sql);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            logger.error("Failed to execute Book count query", e);
            throw new DatabaseException("Database error during Book counting", e);
        } finally {
            closeResultSet(rs);
            closeStatement(ps);
            closeConnection(conn);
            logger.debug("Book countBooks execution time: {} ms", System.currentTimeMillis() - start);
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Category category = new Category.Builder()
                .id(rs.getInt("category_id"))
                .name(rs.getString("category_name"))
                .description(rs.getString("category_desc"))
                .build();

        return new Book.Builder()
                .id(rs.getLong("id"))
                .title(rs.getString("title"))
                .isbn(rs.getString("isbn"))
                .author(rs.getString("author"))
                .publisher(rs.getString("publisher"))
                .publicationYear(rs.getInt("publication_year"))
                .totalCopies(rs.getInt("total_copies"))
                .availableCopies(rs.getInt("available_copies"))
                .category(category)
                .createdAt(rs.getTimestamp("created_at").toLocalDateTime())
                .build();
    }
}
