package com.cuahang.quanao.dto.request;

import com.cuahang.quanao.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record OrderRequest(
    @NotNull Long addressId,
    String note,
    String promotionCode,
    PaymentMethod paymentMethod,
    List<@Valid OrderItemRequest> items
) {
    public record OrderItemRequest(
        @NotNull Long variantId,
        @NotNull @Min(value = 1, message = "Số lượng tối thiểu là 1") Integer quantity
    ) {}
}
