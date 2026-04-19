package com.library.lms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.library.lms.dto.BookRequest;
import com.library.lms.exception.BadRequestException;
import com.library.lms.exception.ConflictException;
import com.library.lms.model.AvailabilityStatus;
import com.library.lms.model.Book;
import com.library.lms.repository.BookRepository;
import com.library.lms.service.impl.BookServiceImpl;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
