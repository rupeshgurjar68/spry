package com.library.lms.repository;

import com.library.lms.model.Book;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {
    Optional<Book> findByIdAndDeletedAtIsNull(Long id);

    Optional<Book> findByIsbnAndDeletedAtIsNull(String isbn);

    boolean existsByIsbnAndDeletedAtIsNull(String isbn);

    Page<Book> findByDeletedAtIsNullAndAuthorContainingIgnoreCase(String author, Pageable pageable);

    Page<Book> findByDeletedAtIsNullAndPublishedYear(Integer publishedYear, Pageable pageable);

    Page<Book> findByDeletedAtIsNullAndAuthorContainingIgnoreCaseAndPublishedYear(
            String author, Integer publishedYear, Pageable pageable);

    Page<Book> findByDeletedAtIsNull(Pageable pageable);

    @Query("""
            select b from Book b
            where b.deletedAt is null
              and (lower(b.title) like lower(concat('%', :query, '%'))
               or lower(b.author) like lower(concat('%', :query, '%')))
            """)
    Page<Book> searchActiveBooks(String query, Pageable pageable);
}
