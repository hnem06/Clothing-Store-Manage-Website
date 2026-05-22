package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {
    List<CategoryResponse> getAllCategories();
    List<CategoryResponse> getFlatCategories();
    CategoryResponse getById(Long id);
    CategoryResponse create(String name, String description, Long parentId, String imageUrl);
    CategoryResponse update(Long id, String name, String description, String imageUrl);
    void delete(Long id);
}
