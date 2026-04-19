package com.library.lms.service;

import com.library.lms.dto.WishlistRequest;

public interface WishlistService {
    void addToWishlist(Long bookId, WishlistRequest request);
}
