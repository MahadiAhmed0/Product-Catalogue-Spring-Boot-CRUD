package com.ass1.assignement1.controller;

import com.ass1.assignement1.dto.PageResponse;
import com.ass1.assignement1.dto.ProductRequest;
import com.ass1.assignement1.dto.ProductResponse;
import com.ass1.assignement1.exception.ProductNotFoundException;
import com.ass1.assignement1.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService service;

    private static final ProductResponse LAPTOP = new ProductResponse(1L, "Laptop", "16GB RAM",
            new BigDecimal("999.99"), 5, "Electronics", LocalDateTime.now(), LocalDateTime.now());

    @Test
    void create_returns201WithLocationAndBody() throws Exception {
        when(service.create(any(ProductRequest.class))).thenReturn(LAPTOP);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Laptop","description":"16GB RAM","price":999.99,
                                 "quantity":5,"category":"Electronics"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/products/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.price").value(999.99));
    }

    @Test
    void create_returns400WithFieldErrors_whenInvalid() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"L","price":0,"quantity":-1,"category":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/products"))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(hasItems("name", "price", "quantity", "category")));

        verifyNoInteractions(service);
    }

    @Test
    void create_returns400_whenBodyIsMalformed() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void get_returns404WithErrorBody_whenMissing() throws Exception {
        when(service.findById(99L)).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Product with id 99 not found"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void list_passesFiltersAndPaginationToService() throws Exception {
        when(service.findAll(eq("Electronics"), eq("lap"), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(LAPTOP), 0, 5, 1, 1, true, true));

        mockMvc.perform(get("/api/products")
                        .param("category", "Electronics")
                        .param("name", "lap")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Laptop"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(5));

        verify(service).findAll(eq("Electronics"), eq("lap"),
                eq(PageRequest.of(0, 5, Sort.by("price").descending())));
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());

        verify(service).delete(1L);
    }

    @Test
    void delete_returns404_whenMissing() throws Exception {
        doThrow(new ProductNotFoundException(5L)).when(service).delete(5L);

        mockMvc.perform(delete("/api/products/5"))
                .andExpect(status().isNotFound());
    }

    @Test
    void get_returns400_whenIdIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/products/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"));
    }
}
