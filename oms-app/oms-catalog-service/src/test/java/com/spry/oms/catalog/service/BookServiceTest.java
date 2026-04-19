package com.spry.oms.catalog.service;

import com.spry.oms.catalog.api.BookDtos;
import com.spry.oms.catalog.domain.Book;
import com.spry.oms.catalog.domain.WishlistEntry;
import com.spry.oms.catalog.integration.CustomerFeignClient;
import com.spry.oms.catalog.messaging.CatalogEventPublisher;
import com.spry.oms.catalog.repository.BookRepository;
import com.spry.oms.catalog.repository.WishlistRepository;
import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.exception.NotFoundException;
import com.spry.oms.catalog.integration.CustomerSnapshot;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private WishlistRepository wishlistRepository;
    @Mock
    private CustomerFeignClient customerFeignClient;
    @Mock
    private CatalogEventPublisher catalogEventPublisher;

    @InjectMocks
    private BookService bookService;

    @BeforeEach
    void stubCustomer() {
        lenient().when(customerFeignClient.getCustomer(any()))
                .thenReturn(ApiResponse.ok(new CustomerSnapshot(1L, "n", "e", "a"), "ok"));
    }

    @Test
    void create_savesBook() {
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> {
            Book b = inv.getArgument(0);
            b.setId(9L);
            return b;
        });

        BookDtos.BookResponse res = bookService.create(
                new BookDtos.BookRequest("T", "A", "ISBN", 3));

        assertThat(res.id()).isEqualTo(9L);
        assertThat(res.title()).isEqualTo("T");
    }

    @Test
    void getAll_mapsResults() {
        Book b = new Book();
        b.setId(1L);
        b.setTitle("T");
        b.setAuthor("A");
        b.setIsbn("I");
        b.setAvailableCopies(2);
        when(bookRepository.findAll()).thenReturn(List.of(b));

        assertThat(bookService.getAll()).hasSize(1);
    }

    @Test
    void returnBook_incrementsStock() {
        Book b = new Book();
        b.setId(2L);
        b.setTitle("T");
        b.setAuthor("A");
        b.setIsbn("I");
        b.setAvailableCopies(1);
        when(bookRepository.findById(2L)).thenReturn(Optional.of(b));
        when(bookRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookDtos.BookResponse res = bookService.returnBook(2L, 1);
        assertThat(res.availableCopies()).isEqualTo(2);
    }

    @Test
    void returnBook_whenRestockedFromZero_withNoWishlist_doesNotPublishEvent() {
        Book b = new Book();
        b.setId(3L);
        b.setTitle("T");
        b.setAuthor("A");
        b.setIsbn("I");
        b.setAvailableCopies(0);
        when(bookRepository.findById(3L)).thenReturn(Optional.of(b));
        when(bookRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(wishlistRepository.findByBookId(3L)).thenReturn(List.of());

        bookService.returnBook(3L, 1);

        verify(catalogEventPublisher, never()).publishBookStockRestored(any());
    }

    @Test
    void addWishlist_savesEntry() {
        Book b = new Book();
        b.setId(4L);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(b));

        bookService.addWishlist(new BookDtos.WishlistRequest(1L, 4L));

        verify(wishlistRepository).save(any(WishlistEntry.class));
    }

    @Test
    void addWishlist_throwsWhenCustomerUnknown() {
        when(customerFeignClient.getCustomer(99L)).thenThrow(mock(FeignException.NotFound.class));

        assertThatThrownBy(() -> bookService.addWishlist(new BookDtos.WishlistRequest(99L, 1L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void publishWishlistNotificationsAsync_noEntries_returnsEarly() {
        Book b = new Book();
        b.setId(7L);
        when(bookRepository.findById(7L)).thenReturn(Optional.of(b));
        when(wishlistRepository.findByBookId(7L)).thenReturn(List.of());

        bookService.publishWishlistNotificationsAsync(7L);

        verify(catalogEventPublisher, never()).publishBookStockRestored(any());
    }
}
