package com.library.lms.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.library.lms.dto.WishlistRequest;
import com.library.lms.exception.NotFoundException;
import com.library.lms.model.Book;
import com.library.lms.repository.BookRepository;
import com.library.lms.repository.WishlistEntryRepository;
import com.library.lms.service.impl.WishlistServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WishlistServiceImplTest {

    @Mock
    private WishlistEntryRepository wishlistEntryRepository;
    @Mock
    private BookRepository bookRepository;
    @InjectMocks
    private WishlistServiceImpl wishlistService;

    @Test
    void shouldThrowWhenBookNotFound() {
        when(bookRepository.findByIdAndDeletedAtIsNull(5L)).thenReturn(Optional.empty());
        WishlistRequest req = new WishlistRequest();
        req.setUserId(1L);

        assertThatThrownBy(() -> wishlistService.addToWishlist(5L, req)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldSaveWishlistEntry() {
        Book book = new Book();
        book.setId(2L);
        when(bookRepository.findByIdAndDeletedAtIsNull(2L)).thenReturn(Optional.of(book));
        WishlistRequest req = new WishlistRequest();
        req.setUserId(7L);

        wishlistService.addToWishlist(2L, req);

        verify(wishlistEntryRepository).save(any());
    }
}
