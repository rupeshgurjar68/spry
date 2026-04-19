package com.spry.oms.catalog.api;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.catalog.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(OmsApiPaths.BOOKS)
public class BookController {
    private final BookService bookService;

    @PostMapping
    public ResponseEntity<ApiResponse<BookDtos.BookResponse>> create(@Valid @RequestBody BookDtos.BookRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(bookService.create(req), "Book created"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BookDtos.BookResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(bookService.getAll(), "Books fetched"));
    }

    @PostMapping("/wishlist")
    public ResponseEntity<ApiResponse<String>> addWishlist(@Valid @RequestBody BookDtos.WishlistRequest req) {
        bookService.addWishlist(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("added", "Wishlist entry created"));
    }

    @PatchMapping("/{id}/return")
    public ResponseEntity<ApiResponse<BookDtos.BookResponse>> returnBook(@PathVariable Long id, @RequestParam(defaultValue = "1") int count) {
        return ResponseEntity.ok(ApiResponse.ok(bookService.returnBook(id, count), "Book stock updated"));
    }
}
