package com.spry.oms.order.api;

import com.spry.oms.order.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {
    }

    public record CreateOrderRequest(
            @NotNull Long customerId,
            @NotNull LocalDate orderDate,
            @NotEmpty List<@Valid CreateOrderItemRequest> items
    ) {
    }

    public record CreateOrderItemRequest(
            @NotNull @Size(min = 1, max = 180) String itemName,
            @NotNull @DecimalMin("0.01") BigDecimal price,
            @NotNull @Min(1) Integer quantity
    ) {
    }

    public record UpdateStatusRequest(@NotNull OrderStatus status) {
    }

    public record OrderItemResponse(String itemName, BigDecimal price, Integer quantity) {
    }

    public record OrderResponse(
            Long id,
            Long customerId,
            LocalDate orderDate,
            OrderStatus status,
            BigDecimal totalValue,
            List<OrderItemResponse> items
    ) {
    }
}
