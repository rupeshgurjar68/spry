package com.spry.oms.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.spry.oms.common.events.OrderConfirmedEvent;
import com.spry.oms.common.events.OrderTopics;
import com.spry.oms.notification.domain.StoredNotification;
import com.spry.oms.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS-style read model: optional cross-domain notification on order confirmation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @KafkaListener(topics = OrderTopics.ORDER_CONFIRMED, groupId = "notification-orders")
    @Transactional
    public void onOrderConfirmed(String payload) {
        try {
            OrderConfirmedEvent event = objectMapper.readValue(payload, OrderConfirmedEvent.class);
            StoredNotification n = new StoredNotification();
            n.setCustomerId(event.customerId());
            n.setMessage("Your order #" + event.orderId() + " is confirmed. Total: " + event.totalValue());
            notificationRepository.save(n);
            log.info("Stored order confirmation notification orderId={}", event.orderId());
        } catch (Exception e) {
            log.error("Failed to process order event: {}", e.getMessage());
            throw new IllegalStateException(e);
        }
    }
}
