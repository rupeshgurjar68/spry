package com.spry.oms.notification.repository;

import com.spry.oms.notification.domain.StoredNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<StoredNotification, Long> {
    List<StoredNotification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
