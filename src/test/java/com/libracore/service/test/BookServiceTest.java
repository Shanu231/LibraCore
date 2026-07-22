package com.libracore.service.test;

import com.libracore.dao.BookDAO;
import com.libracore.exception.BusinessRuleViolationException;
import com.libracore.exception.DuplicateEntityException;
import com.libracore.exception.ValidationException;
import com.libracore.model.Book;
import com.libracore.model.Category;
import com.libracore.service.AuditService;
import com.libracore.service.BookService;
import com.libracore.service.impl.BookServiceImpl;
import com.libracore.test.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for BookServiceImpl using Mockito.
 */
@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookDAO bookDAO;

    @Mock
    private AuditService auditService;

    private BookService bookService;
    private Category testCategory;

    @BeforeEach
    void setUp() {
        bookService = new BookServiceImpl(bookDAO, auditService);
        testCategory = TestDataFactory.createCategory(1, "Science");
    }

    @Test
    void testAddBook_Success() {
        Book book = TestDataFactory.createBook(1L, "9780134494166", testCategory);
        when(bookDAO.findByIsbn("9780134494166")).thenReturn(Optional.empty());
        when(bookDAO.save(any(Book.class))).thenReturn(book);

        Book saved = bookService.addBook(book);

        assertThat(saved).isNotNull();
        assertThat(saved.getTitle()).isEqualTo("Clean Architecture");
        verify(bookDAO).save(book);
        verify(auditService).log(isNull(), eq("ADD_BOOK"), anyString());
    }

    @Test
    void testAddBook_DuplicateIsbn_Failure() {
        Book book = TestDataFactory.createBook(1L, "9780134494166", testCategory);
        when(bookDAO.findByIsbn("9780134494166")).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> bookService.addBook(book))
                .isInstanceOf(DuplicateEntityException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void testAddBook_InvalidIsbn_Failure() {
        Book book = TestDataFactory.createBook(1L, "short-isbn", testCategory);

        assertThatThrownBy(() -> bookService.addBook(book))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void testDeleteBook_Success() {
        Book book = TestDataFactory.createBook(1L, "9780134494166", testCategory);
        // 5 total copies, 5 available copies => 0 active checkouts
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        bookService.deleteBook(1L);

        verify(bookDAO).deleteById(1L);
        verify(auditService).log(isNull(), eq("DELETE_BOOK"), anyString());
    }

    @Test
    void testDeleteBook_ActiveCheckouts_Failure() {
        // 5 total, 4 available => 1 checkout active
        Book book = new Book.Builder()
                .id(1L)
                .title("Clean Architecture")
                .isbn("9780134494166")
                .author("Robert C. Martin")
                .totalCopies(5)
                .availableCopies(4)
                .category(testCategory)
                .publicationYear(2017)
                .build();

        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        assertThatThrownBy(() -> bookService.deleteBook(1L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("active checked-out copies");

        verify(bookDAO, never()).deleteById(anyLong());
    }

    @Test
    void testUpdateInventory_Success() {
        Book book = TestDataFactory.createBook(1L, "9780134494166", testCategory);
        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        bookService.updateInventory(1L, 10);

        verify(bookDAO).update(argThat(b -> b.getTotalCopies() == 10 && b.getAvailableCopies() == 10));
    }

    @Test
    void testUpdateInventory_BelowCheckedOut_Failure() {
        // 5 total, 3 available => 2 checked out
        Book book = new Book.Builder()
                .id(1L)
                .title("Clean Architecture")
                .isbn("9780134494166")
                .author("Robert C. Martin")
                .totalCopies(5)
                .availableCopies(3)
                .category(testCategory)
                .publicationYear(2017)
                .build();

        when(bookDAO.findById(1L)).thenReturn(Optional.of(book));

        // Attempting to adjust total copies to 1 (which is less than 2 checked-out copies) should fail
        assertThatThrownBy(() -> bookService.updateInventory(1L, 1))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Cannot reduce inventory below active borrow count");
    }
}
