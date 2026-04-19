package com.cuahang.quanao.dto.request;

import com.cuahang.quanao.enums.Gender;
import com.cuahang.quanao.enums.ProductSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
    @NotBlank String name,
    String description,
    @NotNull Long categoryId,
    String brand,
    String material,
    Gender gender,
    @NotNull BigDecimal basePrice,
    BigDecimal salePrice,
    Boolean isFeatured,
    List<VariantRequest> variants,
    List<String> imageUrls
) {
    public record VariantRequest(
        ProductSize size,
        String color,
        String colorCode,
        BigDecimal priceAdjustment,
        Integer stockQuantity
    ) {}
}
