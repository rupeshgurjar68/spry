package com.library.lms.repository;

import com.library.lms.model.Book;
import com.library.lms.model.WishlistEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistEntryRepository extends JpaRepository<WishlistEntry, Long> {
    List<WishlistEntry> findByBook(Book book);
}
