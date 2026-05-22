package com.cuahang.quanao.dto.response;

import java.math.BigDecimal;

public record PromotionValidationResponse(
    boolean valid,
    String message,
    String code,
    String name,
    BigDecimal discountAmount
) {}
