package com.spry.oms.catalog.api;

import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.catalog.service.BookService;
import com.spry.oms.security.starter.JwtAuthFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BookController.class)
@AutoConfigureMockMvc(addFilters = false)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private BookService bookService;
    @MockBean
    private JwtAuthFilter jwtAuthFilter;

    @Test
    void create_returnsCreated() throws Exception {
        var req = new BookDtos.BookRequest("T", "A", "ISBN-1", 2);
        when(bookService.create(any())).thenReturn(new BookDtos.BookResponse(1L, "T", "A", "ISBN-1", 2));

        mockMvc.perform(post(OmsApiPaths.BOOKS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void getAll_returnsOk() throws Exception {
        when(bookService.getAll()).thenReturn(List.of());

        mockMvc.perform(get(OmsApiPaths.BOOKS))
                .andExpect(status().isOk());
    }

    @Test
    void addWishlist_returnsCreated() throws Exception {
        doNothing().when(bookService).addWishlist(any());

        mockMvc.perform(post(OmsApiPaths.BOOKS + "/wishlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BookDtos.WishlistRequest(1L, 2L))))
                .andExpect(status().isCreated());
    }

    @Test
    void returnBook_returnsOk() throws Exception {
        when(bookService.returnBook(eq(3L), eq(2)))
                .thenReturn(new BookDtos.BookResponse(3L, "T", "A", "I", 5));

        mockMvc.perform(patch(OmsApiPaths.BOOKS + "/3/return").param("count", "2"))
                .andExpect(status().isOk());
    }
}
