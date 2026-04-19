package com.library.lms.service;

import com.library.lms.dto.BookRequest;
import com.library.lms.dto.BookResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BookService {
    BookResponse createBook(BookRequest request);

    Page<BookResponse> getBooks(String author, Integer publishedYear, Pageable pageable);

    BookResponse getBook(Long id);

    BookResponse updateBook(Long id, BookRequest request);

    void softDeleteBook(Long id);

    Page<BookResponse> searchBooks(String query, Pageable pageable);
}
