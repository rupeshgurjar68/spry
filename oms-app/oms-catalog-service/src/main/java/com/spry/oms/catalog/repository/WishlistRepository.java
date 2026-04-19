package com.spry.oms.catalog.repository;

import com.spry.oms.catalog.domain.WishlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WishlistRepository extends JpaRepository<WishlistEntry, Long> {
    List<WishlistEntry> findByBookId(Long bookId);
}
