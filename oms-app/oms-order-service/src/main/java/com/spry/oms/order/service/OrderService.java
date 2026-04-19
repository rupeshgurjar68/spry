package com.spry.oms.order.service;

import com.spry.oms.common.api.PagedResponse;
import com.spry.oms.common.events.OrderConfirmedEvent;
import com.spry.oms.common.exception.NotFoundException;
import com.spry.oms.order.api.OrderDtos;
import com.spry.oms.order.domain.Order;
import com.spry.oms.order.domain.OrderItem;
import com.spry.oms.order.domain.OrderStatus;
import com.spry.oms.common.exception.ServiceUnavailableException;
import com.spry.oms.order.integration.CustomerFeignClient;
import com.spry.oms.order.messaging.OrderEventPublisher;
import com.spry.oms.order.repository.OrderRepository;
import feign.FeignException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final CustomerFeignClient customerFeignClient;
    private final OrderEventPublisher orderEventPublisher;

    @Transactional
    public OrderDtos.OrderResponse create(OrderDtos.CreateOrderRequest request) {
        validateCustomerExists(request.customerId());
        Order order = new Order();
        order.setCustomerId(request.customerId());
        order.setOrderDate(request.orderDate());
        order.setStatus(OrderStatus.PENDING);

        List<OrderItem> items = request.items().stream().map(item -> {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setItemName(item.itemName());
            orderItem.setPrice(item.price());
            orderItem.setQuantity(item.quantity());
            return orderItem;
        }).toList();
        order.getItems().addAll(items);
        Order saved = orderRepository.save(order);
        finalizeOrderAsync(saved.getId());
        return toResponse(saved);
    }

    private void validateCustomerExists(Long customerId) {
        try {
            var api = customerFeignClient.getCustomer(customerId);
            if (api == null || !api.success() || api.data() == null) {
                throw new NotFoundException("Customer not found");
            }
        } catch (FeignException.NotFound e) {
            throw new NotFoundException("Customer not found");
        } catch (ServiceUnavailableException e) {
            throw e;
        }
    }

    public PagedResponse<OrderDtos.OrderResponse> getByCustomer(Long customerId, int page, int size) {
        var result = orderRepository.findByCustomerId(customerId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PagedResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.hasNext()
        );
    }

    @Transactional
    public OrderDtos.OrderResponse updateStatus(Long orderId, OrderStatus status) {
        Order order = getOrder(orderId);
        order.setStatus(status);
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public void softDelete(Long orderId) {
        orderRepository.delete(getOrder(orderId));
    }

    public BigDecimal getConfirmedTotal(Long orderId) {
        Order order = getOrder(orderId);
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Order is not confirmed yet");
        }
        return order.getTotalValue();
    }

    @Async
    @Transactional
    public void finalizeOrderAsync(Long orderId) {
        log.info("Finalizing order in background. orderId={}", orderId);
        Order order = getOrder(orderId);
        BigDecimal total = order.getItems().stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotalValue(total);
        order.setStatus(OrderStatus.CONFIRMED);
        orderRepository.save(order);
        orderEventPublisher.publishOrderConfirmed(new OrderConfirmedEvent(
                order.getId(), order.getCustomerId(), total, Instant.now()
        ));
        log.info("Order finalized. orderId={} totalValue={}", orderId, total);
    }

    private Order getOrder(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));
    }

    private OrderDtos.OrderResponse toResponse(Order order) {
        return new OrderDtos.OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getOrderDate(),
                order.getStatus(),
                order.getTotalValue(),
                order.getItems().stream()
                        .map(i -> new OrderDtos.OrderItemResponse(i.getItemName(), i.getPrice(), i.getQuantity()))
                        .toList()
        );
    }
}
