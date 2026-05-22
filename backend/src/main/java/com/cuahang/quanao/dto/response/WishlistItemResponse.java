package com.cuahang.quanao.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WishlistItemResponse(
    Long id,
    Long productId,
    String productName,
    String productSlug,
    String imageUrl,
    BigDecimal basePrice,
    BigDecimal salePrice,
    LocalDateTime createdAt
) {}
