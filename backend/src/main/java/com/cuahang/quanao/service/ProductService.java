package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.ProductRequest;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.dto.response.ProductResponse;
import com.cuahang.quanao.enums.Gender;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    ProductResponse create(ProductRequest request);
    ProductResponse update(Long id, ProductRequest request);
    void delete(Long id);
    ProductResponse getBySlug(String slug);
    ProductResponse getById(Long id);
    PagedResponse<ProductResponse> filter(Long categoryId, Gender gender,
            BigDecimal minPrice, BigDecimal maxPrice, String keyword,
            int page, int size, String sortBy);
    List<ProductResponse> getFeatured();
    List<ProductResponse> getRelated(Long productId);
}
