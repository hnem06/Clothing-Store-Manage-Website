package com.cuahang.quanao.dto.response;

public record StoreSettingResponse(
    Boolean websiteStatus,
    String address,
    String hotline,
    String email,
    String facebookLink,
    String instagramLink,
    String tiktokLink,
    String copyrightText
) {}
