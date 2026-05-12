package com.cuahang.quanao.dto.response;

import java.time.LocalDateTime;

public record ReviewResponse(
    Long id,
    Integer rating,
    String comment,
    Boolean isApproved,
    String userName,
    String userEmail,
    Long productId,
    String productName,
    LocalDateTime createdAt
) {}
