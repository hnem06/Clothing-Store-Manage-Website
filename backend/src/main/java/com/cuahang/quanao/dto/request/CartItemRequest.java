package com.cuahang.quanao.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartItemRequest(
    @NotNull Long variantId,
    @NotNull @Min(value = 1, message = "Số lượng tối thiểu là 1") Integer quantity
) {}
