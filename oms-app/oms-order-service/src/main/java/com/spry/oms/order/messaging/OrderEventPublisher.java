package com.spry.oms.order.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.spry.oms.common.events.OrderConfirmedEvent;
import com.spry.oms.common.events.OrderTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    public void publishOrderConfirmed(OrderConfirmedEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(OrderTopics.ORDER_CONFIRMED, String.valueOf(event.orderId()), json)
                    .whenComplete((r, e) -> {
                        if (e != null) {
                            log.error("Failed to publish order confirmed: {}", e.getMessage());
                        } else {
                            log.debug("Published {} to {}", OrderTopics.ORDER_CONFIRMED, event.orderId());
                        }
                    });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Serialization failed", e);
        }
    }
}
