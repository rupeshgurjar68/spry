package com.spry.oms.catalog.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.spry.oms.common.events.BookStockRestoredEvent;
import com.spry.oms.common.events.CatalogTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogEventPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    public void publishBookStockRestored(BookStockRestoredEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(CatalogTopics.BOOK_STOCK_RESTORED, String.valueOf(event.bookId()), json);
            log.info("Published book stock restored event bookId={}", event.bookId());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish catalog event", e);
        }
    }
}
