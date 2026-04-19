package com.spry.oms.common.events;

import java.time.Instant;
import java.util.List;

public record BookStockRestoredEvent(
        long bookId,
        String title,
        List<Long> wishlistedCustomerIds,
        Instant occurredAt
) {
}
