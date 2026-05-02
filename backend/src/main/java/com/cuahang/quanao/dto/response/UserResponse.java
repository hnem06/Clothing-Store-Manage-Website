package com.cuahang.quanao.dto.response;

import java.math.BigDecimal;

public record UserResponse(Long id, String email, String fullName, String phone, String avatarUrl, String role, Boolean isActive, String lockReason, BigDecimal balance) {}
