package com.ass1.assignement1;

import com.ass1.assignement1.entity.Product;
import com.ass1.assignement1.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository repository;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(product("Gaming Laptop", "999.00", "Electronics"));
        repository.save(product("Laptop Stand", "35.50", "Accessories"));
        repository.save(product("Smartphone", "650.00", "electronics"));
        repository.save(product("Notebook 100%", "4.20", "Stationery"));
    }

    @Test
    void filtersByCategoryCaseInsensitively() throws Exception {
        mockMvc.perform(get("/api/products").param("category", "ELECTRONICS").param("sort", "name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].name").value(contains("Gaming Laptop", "Smartphone")));
    }

    @Test
    void searchesByNameContainsCaseInsensitively() throws Exception {
        mockMvc.perform(get("/api/products").param("name", "LAPTOP").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Gaming Laptop", "Laptop Stand")));
    }

    @Test
    void treatsLikeWildcardsInSearchLiterally() throws Exception {
        mockMvc.perform(get("/api/products").param("name", "100%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name").value(contains("Notebook 100%")));
    }

    @Test
    void combinesFiltersWithPagination() throws Exception {
        mockMvc.perform(get("/api/products").param("page", "1").param("size", "2").param("sort", "price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[*].name").value(contains("Smartphone", "Gaming Laptop")));
    }

    @Test
    void rejectsUnknownSortField() throws Exception {
        mockMvc.perform(get("/api/products").param("sort", "secret,desc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Cannot sort by 'secret'")));
    }

    @Test
    void updateChangesFieldsAndKeepsCreatedAt() throws Exception {
        Product saved = repository.findAll().get(0);

        mockMvc.perform(put("/api/products/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Renamed","price":12.34,"quantity":0,"category":"Misc"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void swaggerUiShortPathRedirectsToSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui.html"));
    }

    private static Product product(String name, String price, String category) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal(price));
        p.setQuantity(10);
        p.setCategory(category);
        return p;
    }
}
