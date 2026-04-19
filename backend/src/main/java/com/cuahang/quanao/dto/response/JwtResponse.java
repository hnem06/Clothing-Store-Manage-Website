package com.cuahang.quanao.dto.response;

public record JwtResponse(String accessToken, String tokenType, UserResponse user) {
    public JwtResponse(String accessToken, UserResponse user) {
        this(accessToken, "Bearer", user);
    }
}
