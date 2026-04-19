package com.library.lms.service.impl;

import com.library.lms.dto.WishlistRequest;
import com.library.lms.exception.NotFoundException;
import com.library.lms.model.WishlistEntry;
import com.library.lms.repository.BookRepository;
import com.library.lms.repository.WishlistEntryRepository;
import com.library.lms.service.WishlistService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class WishlistServiceImpl implements WishlistService {
    private final WishlistEntryRepository wishlistEntryRepository;
    private final BookRepository bookRepository;

    public WishlistServiceImpl(WishlistEntryRepository wishlistEntryRepository, BookRepository bookRepository) {
        this.wishlistEntryRepository = wishlistEntryRepository;
        this.bookRepository = bookRepository;
    }

    @Override
    @Transactional
    public void addToWishlist(Long bookId, WishlistRequest request) {
        log.info("Adding wishlist entry userId={} bookId={}", request.getUserId(), bookId);
        var book = bookRepository.findByIdAndDeletedAtIsNull(bookId)
                .orElseThrow(() -> new NotFoundException("Book not found"));
        WishlistEntry entry = new WishlistEntry();
        entry.setBook(book);
        entry.setUserId(request.getUserId());
        wishlistEntryRepository.save(entry);
        log.info("Wishlist entry added userId={} bookId={}", request.getUserId(), bookId);
    }
}
