package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.StoreSettingRequest;
import com.cuahang.quanao.dto.response.StoreSettingResponse;

public interface StoreSettingService {
    StoreSettingResponse getSettings();
    StoreSettingResponse updateSettings(StoreSettingRequest request);
}
