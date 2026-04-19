package com.spry.oms.common;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.PagedResponse;
import com.spry.oms.common.events.BookStockRestoredEvent;
import com.spry.oms.common.events.OrderConfirmedEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CommonTypesTest {

    @Test
    void apiResponse_ok() {
        ApiResponse<String> r = ApiResponse.ok("d", "msg");
        assertThat(r.success()).isTrue();
        assertThat(r.data()).isEqualTo("d");
        assertThat(r.message()).isEqualTo("msg");
    }

    @Test
    void pagedResponse_record() {
        PagedResponse<String> p = new PagedResponse<>(List.of("a"), 0, 10, 1, 1, false);
        assertThat(p.items()).containsExactly("a");
        assertThat(p.hasNext()).isFalse();
    }

    @Test
    void orderConfirmedEvent_record() {
        var e = new OrderConfirmedEvent(1L, 2L, BigDecimal.TEN, Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(e.orderId()).isEqualTo(1L);
        assertThat(e.customerId()).isEqualTo(2L);
    }

    @Test
    void bookStockRestoredEvent_record() {
        var e = new BookStockRestoredEvent(9L, "T", List.of(1L, 2L), Instant.now());
        assertThat(e.bookId()).isEqualTo(9L);
    }
}
