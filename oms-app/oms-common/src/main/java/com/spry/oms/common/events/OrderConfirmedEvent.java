package com.spry.oms.common.events;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderConfirmedEvent(
        long orderId,
        long customerId,
        BigDecimal totalValue,
        Instant occurredAt
) {
}
