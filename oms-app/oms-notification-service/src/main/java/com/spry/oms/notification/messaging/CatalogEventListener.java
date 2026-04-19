package com.spry.oms.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.spry.oms.common.events.BookStockRestoredEvent;
import com.spry.oms.common.events.CatalogTopics;
import com.spry.oms.notification.domain.StoredNotification;
import com.spry.oms.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogEventListener {
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @KafkaListener(topics = CatalogTopics.BOOK_STOCK_RESTORED, groupId = "notification-catalog")
    @Transactional
    public void onBookStockRestored(String payload) {
        try {
            BookStockRestoredEvent event = objectMapper.readValue(payload, BookStockRestoredEvent.class);
            for (Long customerId : event.wishlistedCustomerIds()) {
                StoredNotification n = new StoredNotification();
                n.setCustomerId(customerId);
                n.setMessage("Wishlisted book available: " + event.title());
                notificationRepository.save(n);
                log.info("Stored wishlist notification customerId={} bookId={}", customerId, event.bookId());
            }
        } catch (Exception e) {
            log.error("Failed to process catalog event: {}", e.getMessage());
            throw new IllegalStateException(e);
        }
    }
}
