package com.library.lms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.library.lms.dto.BookRequest;
import com.library.lms.exception.BadRequestException;
import com.library.lms.exception.ConflictException;
import com.library.lms.exception.NotFoundException;
import com.library.lms.model.AvailabilityStatus;
import com.library.lms.model.Book;
import com.library.lms.repository.BookRepository;
import com.library.lms.service.impl.BookServiceImpl;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {
    @Mock
    private BookRepository bookRepository;
    @Mock
    private NotificationService notificationService;
    @InjectMocks
    private BookServiceImpl bookService;

    @Test
    void shouldThrowWhenIsbnIsDuplicate() {
        BookRequest request = request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear());
        when(bookRepository.existsByIsbnAndDeletedAtIsNull("123-ABC")).thenReturn(true);
        assertThatThrownBy(() -> bookService.createBook(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("isbn");
    }

    @Test
    void shouldThrowWhenPublishedYearIsFutureYear() {
        BookRequest request = request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear() + 1);
        assertThatThrownBy(() -> bookService.createBook(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("future");
    }

    @Test
    void shouldTriggerAsyncNotificationOnReturnedBook() {
        Book stored = new Book();
        stored.setId(1L);
        stored.setTitle("Domain Driven Design");
        stored.setIsbn("123-ABC");
        stored.setAvailabilityStatus(AvailabilityStatus.BORROWED);
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(stored));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var updated = bookService.updateBook(1L, request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear()));

        assertThat(updated.getAvailabilityStatus()).isEqualTo(AvailabilityStatus.AVAILABLE);
        verify(notificationService).notifyWishlistedUsers(stored);
    }

    @Test
    void shouldNotTriggerNotificationWhenStillBorrowed() {
        Book stored = new Book();
        stored.setId(1L);
        stored.setTitle("Clean Code");
        stored.setIsbn("123-ABC");
        stored.setAvailabilityStatus(AvailabilityStatus.BORROWED);
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(stored));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        bookService.updateBook(1L, request(AvailabilityStatus.BORROWED, LocalDate.now().getYear()));

        verify(notificationService, never()).notifyWishlistedUsers(any(Book.class));
    }

    @Test
    void shouldCreateBookWhenValid() {
        BookRequest req = request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear());
        when(bookRepository.existsByIsbnAndDeletedAtIsNull("123-ABC")).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> {
            Book b = invocation.getArgument(0);
            b.setId(99L);
            return b;
        });

        var created = bookService.createBook(req);

        assertThat(created.getId()).isEqualTo(99L);
        assertThat(created.getTitle()).isEqualTo("Sample Book");
    }

    @Test
    void shouldFetchBooksWithNoFilters() {
        Pageable pageable = PageRequest.of(0, 10);
        Book b = sampleBook();
        when(bookRepository.findByDeletedAtIsNull(pageable)).thenReturn(new PageImpl<>(java.util.List.of(b)));

        var page = bookService.getBooks(null, null, pageable);

        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().getFirst().getIsbn()).isEqualTo("123-ABC");
    }

    @Test
    void shouldFetchBooksByAuthorOnly() {
        Pageable pageable = PageRequest.of(0, 10);
        Book b = sampleBook();
        when(bookRepository.findByDeletedAtIsNullAndAuthorContainingIgnoreCase("Fowler", pageable))
                .thenReturn(new PageImpl<>(java.util.List.of(b)));

        var page = bookService.getBooks("Fowler", null, pageable);

        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    void shouldFetchBooksByPublishedYearOnly() {
        Pageable pageable = PageRequest.of(0, 10);
        Book b = sampleBook();
        when(bookRepository.findByDeletedAtIsNullAndPublishedYear(2018, pageable))
                .thenReturn(new PageImpl<>(java.util.List.of(b)));

        var page = bookService.getBooks(null, 2018, pageable);

        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    void shouldFetchBooksByAuthorAndYear() {
        Pageable pageable = PageRequest.of(0, 10);
        Book b = sampleBook();
        when(bookRepository.findByDeletedAtIsNullAndAuthorContainingIgnoreCaseAndPublishedYear(
                        "Fowler", 2018, pageable))
                .thenReturn(new PageImpl<>(java.util.List.of(b)));

        var page = bookService.getBooks("Fowler", 2018, pageable);

        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    void shouldThrowWhenBookNotFoundById() {
        when(bookRepository.findByIdAndDeletedAtIsNull(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBook(42L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldThrowWhenUpdatingMissingBook() {
        when(bookRepository.findByIdAndDeletedAtIsNull(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.updateBook(2L, request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear())))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldThrowWhenUpdatingToDuplicateIsbn() {
        Book stored = sampleBook();
        stored.setIsbn("OLD-ISBN");
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(stored));
        when(bookRepository.existsByIsbnAndDeletedAtIsNull("123-ABC")).thenReturn(true);

        var req = request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear());

        assertThatThrownBy(() -> bookService.updateBook(1L, req)).isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldAllowUpdateWhenIsbnUnchangedEvenIfDuplicateExistsElsewhere() {
        Book stored = sampleBook();
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(stored));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        bookService.updateBook(1L, request(AvailabilityStatus.AVAILABLE, LocalDate.now().getYear()));

        verify(bookRepository, never()).existsByIsbnAndDeletedAtIsNull(anyString());
    }

    @Test
    void shouldThrowWhenSoftDeleteTargetMissing() {
        when(bookRepository.findByIdAndDeletedAtIsNull(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.softDeleteBook(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldSoftDeleteBook() {
        Book stored = sampleBook();
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(stored));
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        bookService.softDeleteBook(1L);

        assertThat(stored.getDeletedAt()).isNotNull();
    }

    @Test
    void shouldRejectBlankSearchQuery() {
        assertThatThrownBy(() -> bookService.searchBooks("  ", PageRequest.of(0, 10)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("query");
    }

    @Test
    void shouldSearchBooks() {
        Book b = sampleBook();
        when(bookRepository.searchActiveBooks("Ref", PageRequest.of(0, 5)))
                .thenReturn(new PageImpl<>(java.util.List.of(b)));

        var page = bookService.searchBooks("Ref", PageRequest.of(0, 5));

        assertThat(page.getContent()).hasSize(1);
    }

    private Book sampleBook() {
        Book book = new Book();
        book.setId(1L);
        book.setTitle("Sample Book");
        book.setAuthor("Sample Author");
        book.setIsbn("123-ABC");
        book.setPublishedYear(2018);
        book.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        book.setCreatedAt(LocalDateTime.now());
        book.setUpdatedAt(LocalDateTime.now());
        return book;
    }

    private BookRequest request(AvailabilityStatus status, int publishedYear) {
        BookRequest request = new BookRequest();
        request.setTitle("Sample Book");
        request.setAuthor("Sample Author");
        request.setIsbn("123-ABC");
        request.setPublishedYear(publishedYear);
        request.setAvailabilityStatus(status);
        return request;
    }
}
