package com.library.lms.service.impl;

import com.library.lms.dto.BookRequest;
import com.library.lms.dto.BookResponse;
import com.library.lms.exception.BadRequestException;
import com.library.lms.exception.ConflictException;
import com.library.lms.exception.NotFoundException;
import com.library.lms.model.AvailabilityStatus;
import com.library.lms.model.Book;
import com.library.lms.repository.BookRepository;
import com.library.lms.service.BookService;
import com.library.lms.service.NotificationService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class BookServiceImpl implements BookService {
    private final BookRepository bookRepository;
    private final NotificationService notificationService;

    public BookServiceImpl(BookRepository bookRepository, NotificationService notificationService) {
        this.bookRepository = bookRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public BookResponse createBook(BookRequest request) {
        log.info("Creating book isbn={} title={}", request.getIsbn(), request.getTitle());
        validateRequest(request);
        if (bookRepository.existsByIsbnAndDeletedAtIsNull(request.getIsbn())) {
            log.warn("Book creation rejected due to duplicate isbn={}", request.getIsbn());
            throw new ConflictException("Book with same isbn already exists");
        }
        Book book = new Book();
        mapRequestToBook(request, book);
        Book saved = bookRepository.save(book);
        log.info("Book created id={} isbn={}", saved.getId(), saved.getIsbn());
        return mapToResponse(saved);
    }

    @Override
    public Page<BookResponse> getBooks(String author, Integer publishedYear, Pageable pageable) {
        log.debug("Fetching books author={} publishedYear={} page={} size={}",
                author, publishedYear, pageable.getPageNumber(), pageable.getPageSize());
        Page<Book> books;
        if (author != null && publishedYear != null) {
            books = bookRepository.findByDeletedAtIsNullAndAuthorContainingIgnoreCaseAndPublishedYear(
                    author, publishedYear, pageable);
        } else if (author != null) {
            books = bookRepository.findByDeletedAtIsNullAndAuthorContainingIgnoreCase(author, pageable);
        } else if (publishedYear != null) {
            books = bookRepository.findByDeletedAtIsNullAndPublishedYear(publishedYear, pageable);
        } else {
            books = bookRepository.findByDeletedAtIsNull(pageable);
        }
        return books.map(this::mapToResponse);
    }

    @Override
    public BookResponse getBook(Long id) {
        log.debug("Fetching book by id={}", id);
        return mapToResponse(bookRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Book not found")));
    }

    @Override
    @Transactional
    public BookResponse updateBook(Long id, BookRequest request) {
        log.info("Updating book id={} isbn={}", id, request.getIsbn());
        validateRequest(request);
        Book book = bookRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        if (!book.getIsbn().equals(request.getIsbn())
                && bookRepository.existsByIsbnAndDeletedAtIsNull(request.getIsbn())) {
            log.warn("Book update rejected due to duplicate isbn={} for id={}", request.getIsbn(), id);
            throw new ConflictException("Book with same isbn already exists");
        }
        AvailabilityStatus previousStatus = book.getAvailabilityStatus();
        mapRequestToBook(request, book);
        Book saved = bookRepository.save(book);
        if (previousStatus == AvailabilityStatus.BORROWED
                && saved.getAvailabilityStatus() == AvailabilityStatus.AVAILABLE) {
            log.info("Book id={} moved BORROWED->AVAILABLE, triggering async notifications", saved.getId());
            notificationService.notifyWishlistedUsers(saved);
        }
        log.info("Book updated id={} status={}", saved.getId(), saved.getAvailabilityStatus());
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void softDeleteBook(Long id) {
        log.info("Soft deleting book id={}", id);
        Book book = bookRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        book.setDeletedAt(LocalDateTime.now());
        bookRepository.save(book);
        log.info("Book soft deleted id={}", id);
    }

    @Override
    public Page<BookResponse> searchBooks(String query, Pageable pageable) {
        log.debug("Searching books query={} page={} size={}", query, pageable.getPageNumber(), pageable.getPageSize());
        if (query == null || query.isBlank()) {
            log.warn("Book search rejected due to blank query");
            throw new BadRequestException("query parameter is required");
        }
        return bookRepository.searchActiveBooks(query, pageable).map(this::mapToResponse);
    }

    private void validateRequest(BookRequest request) {
        int currentYear = LocalDate.now().getYear();
        if (request.getPublishedYear() != null && request.getPublishedYear() > currentYear) {
            throw new BadRequestException("publishedYear must not be in the future");
        }
    }

    private void mapRequestToBook(BookRequest request, Book book) {
        book.setTitle(request.getTitle());
        book.setAuthor(request.getAuthor());
        book.setIsbn(request.getIsbn());
        book.setPublishedYear(request.getPublishedYear());
        book.setAvailabilityStatus(request.getAvailabilityStatus());
    }

    private BookResponse mapToResponse(Book book) {
        return BookResponse.builder()
                .id(book.getId())
                .title(book.getTitle())
                .author(book.getAuthor())
                .isbn(book.getIsbn())
                .publishedYear(book.getPublishedYear())
                .availabilityStatus(book.getAvailabilityStatus())
                .createdAt(book.getCreatedAt())
                .updatedAt(book.getUpdatedAt())
                .build();
    }
}
