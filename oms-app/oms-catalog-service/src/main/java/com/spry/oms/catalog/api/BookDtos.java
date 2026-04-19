package com.spry.oms.catalog.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class BookDtos {
    private BookDtos() {
    }

    public record BookRequest(
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 120) String author,
            @NotBlank @Size(max = 60) String isbn,
            @NotNull @Min(0) Integer availableCopies
    ) {
    }

    public record BookResponse(Long id, String title, String author, String isbn, Integer availableCopies) {
    }

    public record WishlistRequest(@NotNull Long customerId, @NotNull Long bookId) {
    }
}
