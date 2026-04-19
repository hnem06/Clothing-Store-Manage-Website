package com.cuahang.quanao.dto.request;

import jakarta.validation.constraints.NotNull;

public record CartItemRequest(
    @NotNull Long variantId,
    @NotNull Integer quantity
) {}
