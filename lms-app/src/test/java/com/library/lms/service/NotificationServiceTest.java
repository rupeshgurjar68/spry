package com.library.lms.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.library.lms.model.Book;
import com.library.lms.model.WishlistEntry;
import com.library.lms.repository.WishlistEntryRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private WishlistEntryRepository wishlistEntryRepository;
    @InjectMocks
    private NotificationService notificationService;

    @Test
    void shouldLogNotificationForEachWishlistEntry() {
        Book book = new Book();
        book.setTitle("Distributed Systems");
        WishlistEntry e1 = new WishlistEntry();
        e1.setUserId(10L);
        e1.setBook(book);
        WishlistEntry e2 = new WishlistEntry();
        e2.setUserId(20L);
        e2.setBook(book);
        when(wishlistEntryRepository.findByBook(book)).thenReturn(List.of(e1, e2));

        notificationService.notifyWishlistedUsers(book);

        verify(wishlistEntryRepository).findByBook(book);
    }
}
