package com.cuahang.quanao.dto.request;

import com.cuahang.quanao.enums.InventoryType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record InventoryRequest(
    @NotNull(message = "Biến thể không được để trống") Long variantId,
    @NotNull(message = "Loại không được để trống") InventoryType type,
    @NotNull(message = "Số lượng không được để trống")
    @Min(value = 1, message = "Số lượng tối thiểu là 1") Integer quantity,
    String note
) {}
