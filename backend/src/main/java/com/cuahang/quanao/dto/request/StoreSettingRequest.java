package com.cuahang.quanao.dto.request;

import jakarta.validation.constraints.NotNull;

public record StoreSettingRequest(
    @NotNull Boolean websiteStatus,
    String address,
    String hotline,
    String email,
    String facebookLink,
    String instagramLink,
    String tiktokLink,
    String copyrightText
) {}
