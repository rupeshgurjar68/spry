package com.spry.oms.order.service;

import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.events.OrderConfirmedEvent;
import com.spry.oms.common.exception.NotFoundException;
import com.spry.oms.common.exception.ServiceUnavailableException;
import com.spry.oms.order.api.OrderDtos;
import com.spry.oms.order.domain.Order;
import com.spry.oms.order.domain.OrderItem;
import com.spry.oms.order.domain.OrderStatus;
import com.spry.oms.order.integration.CustomerFeignClient;
import com.spry.oms.order.integration.CustomerSnapshot;
import com.spry.oms.order.messaging.OrderEventPublisher;
import com.spry.oms.order.repository.OrderRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CustomerFeignClient customerFeignClient;
    @Mock
    private OrderEventPublisher orderEventPublisher;

    @InjectMocks
    private OrderService orderService;

    @BeforeEach
    void stubCustomerOk() {
        lenient().when(customerFeignClient.getCustomer(any()))
                .thenReturn(ApiResponse.ok(new CustomerSnapshot(1L, "n", "e", "a"), "ok"));
    }

    @Test
    void create_persistsOrderAndFinalizes() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(10L);
            return o;
        });
        Order finalized = orderWithItems(10L, 1L, OrderStatus.CONFIRMED, new BigDecimal("11.00"));
        when(orderRepository.findById(10L)).thenReturn(Optional.of(finalized));

        var req = new OrderDtos.CreateOrderRequest(1L, LocalDate.of(2026, 1, 2),
                List.of(new OrderDtos.CreateOrderItemRequest("Book", new BigDecimal("5.50"), 2)));

        OrderDtos.OrderResponse res = orderService.create(req);

        assertThat(res.id()).isEqualTo(10L);
        assertThat(res.status()).isEqualTo(OrderStatus.PENDING);
        ArgumentCaptor<OrderConfirmedEvent> cap = ArgumentCaptor.forClass(OrderConfirmedEvent.class);
        verify(orderEventPublisher).publishOrderConfirmed(cap.capture());
        assertThat(cap.getValue().orderId()).isEqualTo(10L);
    }

    @Test
    void create_throwsWhenCustomerMissing() {
        when(customerFeignClient.getCustomer(9L)).thenReturn(ApiResponse.ok(null, "x"));

        var req = new OrderDtos.CreateOrderRequest(9L, LocalDate.now(),
                List.of(new OrderDtos.CreateOrderItemRequest("x", BigDecimal.ONE, 1)));

        assertThatThrownBy(() -> orderService.create(req)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void create_rethrowsServiceUnavailableFromCustomerClient() {
        when(customerFeignClient.getCustomer(1L)).thenThrow(new ServiceUnavailableException("down"));

        var req = new OrderDtos.CreateOrderRequest(1L, LocalDate.now(),
                List.of(new OrderDtos.CreateOrderItemRequest("x", BigDecimal.ONE, 1)));

        assertThatThrownBy(() -> orderService.create(req)).isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    void create_throwsWhenFeignNotFound() {
        when(customerFeignClient.getCustomer(9L)).thenThrow(mock(FeignException.NotFound.class));

        var req = new OrderDtos.CreateOrderRequest(9L, LocalDate.now(),
                List.of(new OrderDtos.CreateOrderItemRequest("x", BigDecimal.ONE, 1)));

        assertThatThrownBy(() -> orderService.create(req)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void getByCustomer_mapsPage() {
        Order o = orderWithItems(1L, 3L, OrderStatus.PENDING, null);
        when(orderRepository.findByCustomerId(eq(3L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(o), PageRequest.of(0, 5), 1));

        var page = orderService.getByCustomer(3L, 0, 5);
        assertThat(page.items()).hasSize(1);
        assertThat(page.items().getFirst().customerId()).isEqualTo(3L);
    }

    @Test
    void updateStatus_persists() {
        Order o = orderWithItems(2L, 1L, OrderStatus.PENDING, null);
        when(orderRepository.findById(2L)).thenReturn(Optional.of(o));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OrderDtos.OrderResponse res = orderService.updateStatus(2L, OrderStatus.SHIPPED);
        assertThat(res.status()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void softDelete_deletes() {
        Order o = orderWithItems(4L, 1L, OrderStatus.PENDING, null);
        when(orderRepository.findById(4L)).thenReturn(Optional.of(o));

        orderService.softDelete(4L);
        verify(orderRepository).delete(o);
    }

    @Test
    void getConfirmedTotal_returnsValueWhenConfirmed() {
        Order o = orderWithItems(5L, 1L, OrderStatus.CONFIRMED, new BigDecimal("42.00"));
        when(orderRepository.findById(5L)).thenReturn(Optional.of(o));

        assertThat(orderService.getConfirmedTotal(5L)).isEqualByComparingTo("42.00");
    }

    @Test
    void getConfirmedTotal_throwsWhenNotConfirmed() {
        Order o = orderWithItems(5L, 1L, OrderStatus.PENDING, null);
        when(orderRepository.findById(5L)).thenReturn(Optional.of(o));

        assertThatThrownBy(() -> orderService.getConfirmedTotal(5L)).isInstanceOf(IllegalStateException.class);
    }

    private static Order orderWithItems(long id, long customerId, OrderStatus status, BigDecimal total) {
        Order order = new Order();
        order.setId(id);
        order.setCustomerId(customerId);
        order.setOrderDate(LocalDate.now());
        order.setStatus(status);
        order.setTotalValue(total);
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setItemName("Book");
        item.setPrice(new BigDecimal("5.50"));
        item.setQuantity(2);
        order.getItems().add(item);
        return order;
    }
}
