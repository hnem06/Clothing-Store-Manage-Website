package com.cuahang.quanao.dto.request;

import com.cuahang.quanao.enums.DiscountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PromotionRequest(
    @NotBlank(message = "Mã khuyến mãi không được để trống") String code,
    @NotBlank(message = "Tên khuyến mãi không được để trống") String name,
    String description,
    @NotNull(message = "Loại giảm giá không được để trống") DiscountType discountType,
    @NotNull(message = "Giá trị giảm giá không được để trống") BigDecimal discountValue,
    BigDecimal minOrderAmount,
    BigDecimal maxDiscount,
    Integer usageLimit,
    @NotNull(message = "Ngày bắt đầu không được để trống") LocalDateTime startDate,
    @NotNull(message = "Ngày kết thúc không được để trống") LocalDateTime endDate,
    Boolean isActive,
    List<Long> productIds
) {}
