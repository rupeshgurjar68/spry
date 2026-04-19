package com.spry.oms.order.api;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.common.api.PagedResponse;
import com.spry.oms.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequiredArgsConstructor
@RequestMapping(OmsApiPaths.ORDERS)
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> create(@Valid @RequestBody OrderDtos.CreateOrderRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(orderService.create(req), "Order accepted for processing"));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<ApiResponse<PagedResponse<OrderDtos.OrderResponse>>> byCustomer(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getByCustomer(customerId, page, size), "Orders fetched"));
    }

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<ApiResponse<OrderDtos.OrderResponse>> updateStatus(
            @PathVariable Long orderId, @Valid @RequestBody OrderDtos.UpdateStatusRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.updateStatus(orderId, req.status()), "Order status updated"));
    }

    @GetMapping("/{orderId}/total-value")
    public ResponseEntity<ApiResponse<BigDecimal>> total(@PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getConfirmedTotal(orderId), "Confirmed order total"));
    }

    @DeleteMapping("/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void softDelete(@PathVariable Long orderId) {
        orderService.softDelete(orderId);
    }
}
