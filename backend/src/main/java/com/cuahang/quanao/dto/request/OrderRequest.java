package com.cuahang.quanao.dto.request;

import com.cuahang.quanao.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record OrderRequest(
    @NotNull Long addressId,
    String note,
    String promotionCode,
    PaymentMethod paymentMethod,
    List<OrderItemRequest> items
) {
    public record OrderItemRequest(
        @NotNull Long variantId,
        @NotNull Integer quantity
    ) {}
}
