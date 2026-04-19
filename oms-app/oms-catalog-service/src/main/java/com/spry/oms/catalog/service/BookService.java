package com.spry.oms.catalog.service;

import com.spry.oms.catalog.api.BookDtos;
import com.spry.oms.catalog.domain.Book;
import com.spry.oms.catalog.domain.WishlistEntry;
import com.spry.oms.catalog.integration.CustomerFeignClient;
import com.spry.oms.catalog.messaging.CatalogEventPublisher;
import com.spry.oms.catalog.repository.BookRepository;
import com.spry.oms.catalog.repository.WishlistRepository;
import com.spry.oms.common.events.BookStockRestoredEvent;
import com.spry.oms.common.exception.NotFoundException;
import feign.FeignException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookService {
    private final BookRepository bookRepository;
    private final WishlistRepository wishlistRepository;
    private final CustomerFeignClient customerFeignClient;
    private final CatalogEventPublisher catalogEventPublisher;

    @Transactional
    public BookDtos.BookResponse create(BookDtos.BookRequest request) {
        Book book = new Book();
        book.setTitle(request.title());
        book.setAuthor(request.author());
        book.setIsbn(request.isbn());
        book.setAvailableCopies(request.availableCopies());
        return toResponse(bookRepository.save(book));
    }

    public List<BookDtos.BookResponse> getAll() {
        return bookRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public BookDtos.BookResponse returnBook(Long id, int count) {
        Book book = bookRepository.findById(id).orElseThrow(() -> new NotFoundException("Book not found"));
        int previous = book.getAvailableCopies();
        book.setAvailableCopies(book.getAvailableCopies() + count);
        Book saved = bookRepository.save(book);
        if (previous == 0 && saved.getAvailableCopies() > 0) {
            publishWishlistNotificationsAsync(saved.getId());
        }
        return toResponse(saved);
    }

    @Transactional
    public void addWishlist(BookDtos.WishlistRequest request) {
        validateCustomerExists(request.customerId());
        WishlistEntry entry = new WishlistEntry();
        entry.setBook(bookRepository.findById(request.bookId()).orElseThrow(() -> new NotFoundException("Book not found")));
        entry.setCustomerId(request.customerId());
        wishlistRepository.save(entry);
    }

    private void validateCustomerExists(Long customerId) {
        try {
            var api = customerFeignClient.getCustomer(customerId);
            if (api == null || !api.success() || api.data() == null) {
                throw new NotFoundException("Customer not found");
            }
        } catch (FeignException.NotFound e) {
            throw new NotFoundException("Customer not found");
        }
    }

    @Async
    @Transactional
    public void publishWishlistNotificationsAsync(Long bookId) {
        var entries = wishlistRepository.findByBookId(bookId);
        Book book = bookRepository.findById(bookId).orElseThrow(() -> new NotFoundException("Book not found"));
        List<Long> customerIds = entries.stream().map(WishlistEntry::getCustomerId).distinct().toList();
        if (customerIds.isEmpty()) {
            return;
        }
        catalogEventPublisher.publishBookStockRestored(new BookStockRestoredEvent(
                book.getId(), book.getTitle(), customerIds, Instant.now()
        ));
        log.info("Wishlist stock event published bookId={} recipients={}", bookId, customerIds.size());
    }

    private BookDtos.BookResponse toResponse(Book b) {
        return new BookDtos.BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getAvailableCopies());
    }
}
