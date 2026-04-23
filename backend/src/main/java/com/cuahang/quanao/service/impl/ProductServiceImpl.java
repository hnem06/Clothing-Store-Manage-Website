package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.ProductRequest;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.dto.response.ProductResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.Gender;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final ReviewRepository reviewRepository;

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
            .orElseThrow(() -> new ResourceNotFoundException("Danh mục", request.categoryId()));

        String slug = toSlug(request.name());
        if (productRepository.existsBySlug(slug)) slug = slug + "-" + System.currentTimeMillis();

        Product product = Product.builder()
            .name(request.name()).slug(slug).description(request.description())
            .category(category).brand(request.brand()).material(request.material())
            .gender(request.gender() != null ? request.gender() : Gender.UNISEX)
            .basePrice(request.basePrice()).salePrice(request.salePrice())
            .isFeatured(request.isFeatured() != null && request.isFeatured())
            .isActive(true).viewCount(0).build();
        product = productRepository.save(product);

        if (request.variants() != null) {
            AtomicInteger idx = new AtomicInteger(1);
            for (ProductRequest.VariantRequest vr : request.variants()) {
                ProductVariant variant = ProductVariant.builder()
                    .product(product).size(vr.size()).color(vr.color()).colorCode(vr.colorCode())
                    .sku(product.getId() + "-" + vr.size() + "-" + idx.getAndIncrement())
                    .priceAdjustment(vr.priceAdjustment() != null ? vr.priceAdjustment() : BigDecimal.ZERO)
                    .stockQuantity(vr.stockQuantity() != null ? vr.stockQuantity() : 0)
                    .isActive(true).build();
                variantRepository.save(variant);
            }
        }

        if (request.imageUrls() != null) {
            AtomicInteger order = new AtomicInteger(0);
            for (String url : request.imageUrls()) {
                ProductImage image = ProductImage.builder()
                    .product(product).imageUrl(url).sortOrder(order.getAndIncrement())
                    .isPrimary(order.get() == 1).build();
                imageRepository.save(image);
            }
        }

        return toResponse(productRepository.findById(product.getId()).orElseThrow());
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", id));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setBrand(request.brand());
        product.setMaterial(request.material());
        product.setGender(request.gender());
        product.setBasePrice(request.basePrice());
        product.setSalePrice(request.salePrice());
        if (request.isFeatured() != null) product.setIsFeatured(request.isFeatured());

        if (request.categoryId() != null) {
            Category cat = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục", request.categoryId()));
            product.setCategory(cat);
        }
        productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", id));
        product.setIsActive(false);
        productRepository.save(product);
    }

    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tìm thấy: " + slug));
        product.setViewCount(product.getViewCount() + 1);
        productRepository.save(product);
        return toResponse(product);
    }

    public ProductResponse getById(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", id));
        return toResponse(product);
    }

    public PagedResponse<ProductResponse> filter(Long categoryId, Gender gender,
            BigDecimal minPrice, BigDecimal maxPrice, String keyword,
            int page, int size, String sortBy) {
        Sort sort = switch (sortBy != null ? sortBy : "newest") {
            case "price_asc" -> Sort.by("basePrice").ascending();
            case "price_desc" -> Sort.by("basePrice").descending();
            case "name" -> Sort.by("name").ascending();
            case "popular" -> Sort.by("viewCount").descending();
            default -> Sort.by("createdAt").descending();
        };
        Pageable pageable = PageRequest.of(page, size, sort);

        // Nếu là category cha, mở rộng lọc sang cả sub-categories
        List<Long> categoryIds = null;
        if (categoryId != null) {
            categoryIds = new ArrayList<>();
            categoryIds.add(categoryId);
            List<Long> childIds = categoryRepository.findByParentIdAndIsActiveTrue(categoryId)
                    .stream().map(c -> c.getId()).toList();
            categoryIds.addAll(childIds);
        }

        Page<Product> productPage = productRepository.filterProducts(categoryIds, gender, minPrice, maxPrice, keyword, pageable);

        List<ProductResponse> content = productPage.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(content, productPage.getNumber(), productPage.getSize(),
            productPage.getTotalElements(), productPage.getTotalPages(), productPage.isLast());
    }

    public List<ProductResponse> getFeatured() {
        return productRepository.findByIsFeaturedTrueAndIsActiveTrue().stream().map(this::toResponse).toList();
    }

    public List<ProductResponse> getRelated(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", productId));
        return productRepository.findRelatedProducts(product.getCategory().getId(), productId, PageRequest.of(0, 8))
            .stream().map(this::toResponse).toList();
    }

    public ProductResponse toResponse(Product product) {
        List<ProductResponse.VariantResponse> variants = product.getVariants() != null
            ? product.getVariants().stream().map(v -> new ProductResponse.VariantResponse(
                v.getId(), v.getSize().name(), v.getColor(), v.getColorCode(),
                v.getSku(), v.getPriceAdjustment(), v.getStockQuantity(), v.getIsActive()
            )).toList() : List.of();

        List<ProductResponse.ImageResponse> images = product.getImages() != null
            ? product.getImages().stream().map(i -> new ProductResponse.ImageResponse(
                i.getId(), i.getImageUrl(), i.getAltText(), i.getIsPrimary()
            )).toList() : List.of();

        int totalStock = variants.stream().mapToInt(v -> v.stockQuantity() != null ? v.stockQuantity() : 0).sum();
        Double avgRating = reviewRepository.getAverageRating(product.getId());

        return new ProductResponse(
            product.getId(), product.getName(), product.getSlug(), product.getDescription(),
            product.getCategory() != null ? product.getCategory().getName() : null,
            product.getCategory() != null ? product.getCategory().getId() : null,
            product.getBrand(), product.getMaterial(),
            product.getGender() != null ? product.getGender().name() : null,
            product.getBasePrice(), product.getSalePrice(),
            variants, images, avgRating,
            product.getReviews() != null ? product.getReviews().size() : 0,
            totalStock, product.getIsFeatured()
        );
    }

    private String toSlug(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9\\s-]", "")
            .replaceAll("\\s+", "-").replaceAll("-+", "-").trim();
    }
}
