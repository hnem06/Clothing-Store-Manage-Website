package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.response.CategoryResponse;
import com.cuahang.quanao.entity.Category;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.CategoryRepository;
import com.cuahang.quanao.service.CategoryService;
import com.cuahang.quanao.util.SlugUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final com.cuahang.quanao.repository.ProductRepository productRepository;

    public List<CategoryResponse> getAllCategories() {
        List<Category> roots = categoryRepository.findByParentIsNullAndIsActiveTrue();
        return roots.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<CategoryResponse> getFlatCategories() {
        return categoryRepository.findByIsActiveTrue().stream()
            .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getSlug(),
                c.getDescription(), c.getImageUrl(), c.getSortOrder(), List.of()))
            .collect(Collectors.toList());
    }

    public CategoryResponse getById(Long id) {
        Category cat = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Danh mục", id));
        return toResponse(cat);
    }

    public CategoryResponse create(String name, String description, Long parentId, String imageUrl) {
        if (name == null || name.isBlank()) throw new BadRequestException("Tên danh mục không được để trống");
        name = name.trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIsActiveTrue(name)) {
            throw new BadRequestException("Danh mục \"" + name + "\" đã tồn tại");
        }
        String slug = toSlug(name);
        if (categoryRepository.existsBySlug(slug)) {
            slug = slug + "-" + System.currentTimeMillis();
        }
        Category cat = Category.builder()
            .name(name).slug(slug).description(description).imageUrl(imageUrl)
            .isActive(true).sortOrder(0).build();
        if (parentId != null) {
            Category parent = categoryRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục cha", parentId));
            cat.setParent(parent);
        }
        categoryRepository.save(cat);
        return toResponse(cat);
    }

    public CategoryResponse update(Long id, String name, String description, String imageUrl) {
        Category cat = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Danh mục", id));
        if (name == null || name.isBlank()) throw new BadRequestException("Tên danh mục không được để trống");
        if (categoryRepository.existsByNameIgnoreCaseAndIsActiveTrueAndIdNot(name.trim(), id)) {
            throw new BadRequestException("Danh mục \"" + name.trim() + "\" đã tồn tại");
        }
        cat.setName(name.trim());
        cat.setDescription(description);
        if (imageUrl != null) {
            cat.setImageUrl(imageUrl);
        }
        categoryRepository.save(cat);
        return toResponse(cat);
    }

    public void delete(Long id) {
        Category cat = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Danh mục", id));
        // Không để sản phẩm "mồ côi" (vẫn bán nhưng thuộc danh mục đã ẩn)
        long products = productRepository.countByCategoryIdAndIsActiveTrue(id);
        if (products > 0) {
            throw new BadRequestException("Danh mục còn " + products + " sản phẩm đang bán, hãy chuyển sản phẩm sang danh mục khác trước khi xóa");
        }
        if (!categoryRepository.findByParentIdAndIsActiveTrue(id).isEmpty()) {
            throw new BadRequestException("Danh mục còn danh mục con, hãy xóa hoặc chuyển danh mục con trước");
        }
        cat.setIsActive(false);
        categoryRepository.save(cat);
    }

    private CategoryResponse toResponse(Category cat) {
        List<CategoryResponse> children = cat.getChildren() != null
            ? cat.getChildren().stream().filter(c -> Boolean.TRUE.equals(c.getIsActive())).map(this::toResponse).toList()
            : List.of();
        return new CategoryResponse(cat.getId(), cat.getName(), cat.getSlug(),
            cat.getDescription(), cat.getImageUrl(), cat.getSortOrder(), children);
    }

    private String toSlug(String name) {
        return SlugUtil.toSlug(name, "danh-muc");
    }
}
