package com.library.lms.controller;

import com.library.lms.dto.WishlistRequest;
import com.library.lms.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/{bookId}/wishlist")
@Tag(name = "Wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @PostMapping
    @Operation(summary = "Add a book to user wishlist")
    public ResponseEntity<Void> addWishlist(@PathVariable Long bookId, @Valid @RequestBody WishlistRequest request) {
        wishlistService.addToWishlist(bookId, request);
        return ResponseEntity.accepted().build();
    }
}
