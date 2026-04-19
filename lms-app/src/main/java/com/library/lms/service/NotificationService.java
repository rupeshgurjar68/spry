package com.library.lms.service;

import com.library.lms.model.Book;
import com.library.lms.model.WishlistEntry;
import com.library.lms.repository.WishlistEntryRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final WishlistEntryRepository wishlistEntryRepository;

    public NotificationService(WishlistEntryRepository wishlistEntryRepository) {
        this.wishlistEntryRepository = wishlistEntryRepository;
    }

    @Async
    public void notifyWishlistedUsers(Book book) {
        List<WishlistEntry> entries = wishlistEntryRepository.findByBook(book);
        for (WishlistEntry entry : entries) {
            log.info("Notification prepared for user_id: {} Book [{}] is now available.",
                    entry.getUserId(), book.getTitle());
        }
    }
}
