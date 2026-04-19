package com.spry.oms.order.api;

import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.order.domain.OrderStatus;
import com.spry.oms.order.service.OrderService;
import com.spry.oms.security.starter.JwtAuthFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private OrderService orderService;
    @MockBean
    private JwtAuthFilter jwtAuthFilter;

    @Test
    void create_returnsAccepted() throws Exception {
        var body = new OrderDtos.CreateOrderRequest(1L, LocalDate.of(2026, 1, 2),
                List.of(new OrderDtos.CreateOrderItemRequest("Item", new BigDecimal("2.00"), 1)));
        when(orderService.create(any())).thenReturn(new OrderDtos.OrderResponse(
                9L, 1L, LocalDate.of(2026, 1, 2), OrderStatus.PENDING, null, List.of()));

        mockMvc.perform(post(OmsApiPaths.ORDERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void byCustomer_returnsOk() throws Exception {
        when(orderService.getByCustomer(eq(3L), eq(0), eq(10)))
                .thenReturn(new com.spry.oms.common.api.PagedResponse<>(List.of(), 0, 10, 0, 0, false));

        mockMvc.perform(get(OmsApiPaths.ORDERS + "/customer/3"))
                .andExpect(status().isOk());
    }

    @Test
    void updateStatus_returnsOk() throws Exception {
        when(orderService.updateStatus(eq(1L), eq(OrderStatus.SHIPPED)))
                .thenReturn(new OrderDtos.OrderResponse(1L, 2L, LocalDate.now(), OrderStatus.SHIPPED, null, List.of()));

        mockMvc.perform(patch(OmsApiPaths.ORDERS + "/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OrderDtos.UpdateStatusRequest(OrderStatus.SHIPPED))))
                .andExpect(status().isOk());
    }

    @Test
    void total_returnsOk() throws Exception {
        when(orderService.getConfirmedTotal(5L)).thenReturn(new BigDecimal("10.00"));

        mockMvc.perform(get(OmsApiPaths.ORDERS + "/5/total-value"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(10.0));
    }

    @Test
    void delete_returnsNoContent() throws Exception {
        doNothing().when(orderService).softDelete(7L);

        mockMvc.perform(delete(OmsApiPaths.ORDERS + "/7"))
                .andExpect(status().isNoContent());
    }
}
