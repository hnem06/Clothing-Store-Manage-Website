package com.cuahang.quanao.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record ProductResponse(
    Long id, String name, String slug, String description,
    String categoryName, Long categoryId, String brand, String material, String gender,
    BigDecimal basePrice, BigDecimal salePrice,
    List<VariantResponse> variants, List<ImageResponse> images,
    Double avgRating, Integer reviewCount, Integer totalStock, Boolean isFeatured
) {
    public record VariantResponse(
        Long id, String size, String color, String colorCode, Integer imageIndex,
        String sku, BigDecimal priceAdjustment, Integer stockQuantity, Boolean isActive
    ) {}
    public record ImageResponse(Long id, String imageUrl, String altText, Boolean isPrimary) {}
}
