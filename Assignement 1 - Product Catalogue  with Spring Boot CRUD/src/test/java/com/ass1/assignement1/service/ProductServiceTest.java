package com.ass1.assignement1.service;

import com.ass1.assignement1.dto.PageResponse;
import com.ass1.assignement1.dto.ProductRequest;
import com.ass1.assignement1.dto.ProductResponse;
import com.ass1.assignement1.entity.Product;
import com.ass1.assignement1.exception.InvalidRequestException;
import com.ass1.assignement1.exception.ProductNotFoundException;
import com.ass1.assignement1.mapper.ProductMapper;
import com.ass1.assignement1.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repository, new ProductMapper());
    }

    @Test
    void create_savesMappedEntityAndReturnsResponse() {
        ProductRequest request = new ProductRequest("  Laptop ", "16GB RAM", new BigDecimal("999.99"), 5, "Electronics");
        when(repository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        ProductResponse response = service.create(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Laptop");
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Laptop");
        assertThat(response.price()).isEqualByComparingTo("999.99");
        assertThat(response.category()).isEqualTo("Electronics");
    }

    @Test
    void findById_returnsProduct_whenExists() {
        when(repository.findById(1L)).thenReturn(Optional.of(product(1L, "Phone")));

        ProductResponse response = service.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Phone");
    }

    @Test
    void findById_throwsNotFound_whenMissing() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(42L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void update_appliesChangesToExistingProduct() {
        Product existing = product(1L, "Old name");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(existing)).thenReturn(existing);
        ProductRequest request = new ProductRequest("New name", null, new BigDecimal("15.00"), 0, "Books");

        ProductResponse response = service.update(1L, request);

        assertThat(response.name()).isEqualTo("New name");
        assertThat(response.price()).isEqualByComparingTo("15.00");
        assertThat(response.quantity()).isZero();
        assertThat(response.category()).isEqualTo("Books");
    }

    @Test
    void update_throwsNotFound_whenMissing() {
        when(repository.findById(7L)).thenReturn(Optional.empty());
        ProductRequest request = new ProductRequest("Name", null, BigDecimal.ONE, 1, "Cat");

        assertThatThrownBy(() -> service.update(7L, request)).isInstanceOf(ProductNotFoundException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void delete_removesProduct_whenExists() {
        when(repository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void delete_throwsNotFound_whenMissing() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(ProductNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void findAll_returnsPagedResponse() {
        Pageable pageable = PageRequest.of(0, 2, Sort.by("price").descending());
        when(repository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(product(1L, "A"), product(2L, "B")), pageable, 5));

        PageResponse<ProductResponse> page = service.findAll("Electronics", "a", pageable);

        assertThat(page.content()).hasSize(2);
        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.first()).isTrue();
        assertThat(page.last()).isFalse();
    }

    @Test
    void findAll_rejectsUnknownSortField() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("password"));

        assertThatThrownBy(() -> service.findAll(null, null, pageable))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("password");
        verifyNoInteractions(repository);
    }

    private static Product product(Long id, String name) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setDescription("desc");
        p.setPrice(new BigDecimal("10.00"));
        p.setQuantity(3);
        p.setCategory("Electronics");
        return p;
    }
}
