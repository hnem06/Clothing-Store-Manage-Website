package com.cuahang.quanao.dto.response;

import com.cuahang.quanao.enums.InventoryType;
import java.time.LocalDateTime;

public record InventoryLogResponse(
    Long id,
    InventoryType type,
    Integer quantity,
    String note,
    Long variantId,
    String variantSku,
    String productName,
    String size,
    String color,
    Integer currentStock,
    String createdByName,
    LocalDateTime createdAt
) {}
