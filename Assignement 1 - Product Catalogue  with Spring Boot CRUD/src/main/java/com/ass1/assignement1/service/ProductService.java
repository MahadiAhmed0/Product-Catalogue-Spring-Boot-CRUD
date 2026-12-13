package com.ass1.assignement1.service;

import com.ass1.assignement1.dto.PageResponse;
import com.ass1.assignement1.dto.ProductRequest;
import com.ass1.assignement1.dto.ProductResponse;
import com.ass1.assignement1.entity.Product;
import com.ass1.assignement1.exception.InvalidRequestException;
import com.ass1.assignement1.exception.ProductNotFoundException;
import com.ass1.assignement1.mapper.ProductMapper;
import com.ass1.assignement1.repository.ProductRepository;
import com.ass1.assignement1.repository.ProductSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProductService {

    static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "name", "price", "quantity", "category", "createdAt", "updatedAt");

    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductService(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product saved = repository.save(mapper.toEntity(request));
        return mapper.toResponse(saved);
    }

    public PageResponse<ProductResponse> findAll(String category, String name, Pageable pageable) {
        validateSort(pageable.getSort());
        return PageResponse.from(
                repository.findAll(ProductSpecifications.withFilters(category, name), pageable)
                        .map(mapper::toResponse));
    }

    public ProductResponse findById(Long id) {
        return mapper.toResponse(getProduct(id));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        mapper.updateEntity(product, request);
        return mapper.toResponse(repository.saveAndFlush(product));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }
        repository.deleteById(id);
    }

    private Product getProduct(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private void validateSort(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new InvalidRequestException(
                        "Cannot sort by '%s'. Allowed fields: %s".formatted(order.getProperty(),
                                SORTABLE_FIELDS.stream().sorted().toList()));
            }
        }
    }
}
