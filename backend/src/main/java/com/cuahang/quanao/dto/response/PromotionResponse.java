package com.cuahang.quanao.dto.response;

import com.cuahang.quanao.enums.DiscountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PromotionResponse(
    Long id,
    String code,
    String name,
    String description,
    DiscountType discountType,
    BigDecimal discountValue,
    BigDecimal minOrderAmount,
    BigDecimal maxDiscount,
    Integer usageLimit,
    Integer usedCount,
    LocalDateTime startDate,
    LocalDateTime endDate,
    Boolean isActive,
    List<Long> productIds,
    LocalDateTime createdAt
) {}
