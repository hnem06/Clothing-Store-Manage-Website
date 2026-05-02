package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.StoreSettingRequest;
import com.cuahang.quanao.dto.response.StoreSettingResponse;
import com.cuahang.quanao.entity.StoreSetting;
import com.cuahang.quanao.repository.StoreSettingRepository;
import com.cuahang.quanao.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StoreSettingServiceImpl implements StoreSettingService {

    private final StoreSettingRepository repository;

    private StoreSetting getOrCreateSetting() {
        return repository.findById(1L).orElseGet(() -> {
            StoreSetting defaultSetting = StoreSetting.builder()
                    .id(1L)
                    .websiteStatus(true)
                    .address("123 Nguyễn Huệ, Q.1, TP.HCM")
                    .hotline("0901 234 567")
                    .email("info@fashion.vn")
                    .facebookLink("https://www.facebook.com/profile.php?id=61558547259917")
                    .instagramLink("#")
                    .tiktokLink("#")
                    .copyrightText("© 2026 FASHION Store. All rights reserved.")
                    .build();
            return repository.save(defaultSetting);
        });
    }

    private StoreSettingResponse toResponse(StoreSetting setting) {
        return new StoreSettingResponse(
                setting.getWebsiteStatus(),
                setting.getAddress(),
                setting.getHotline(),
                setting.getEmail(),
                setting.getFacebookLink(),
                setting.getInstagramLink(),
                setting.getTiktokLink(),
                setting.getCopyrightText()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public StoreSettingResponse getSettings() {
        return toResponse(getOrCreateSetting());
    }

    @Override
    @Transactional
    public StoreSettingResponse updateSettings(StoreSettingRequest request) {
        StoreSetting setting = getOrCreateSetting();
        setting.setWebsiteStatus(request.websiteStatus());
        setting.setAddress(request.address());
        setting.setHotline(request.hotline());
        setting.setEmail(request.email());
        setting.setFacebookLink(request.facebookLink());
        setting.setInstagramLink(request.instagramLink());
        setting.setTiktokLink(request.tiktokLink());
        setting.setCopyrightText(request.copyrightText());
        
        setting = repository.save(setting);
        return toResponse(setting);
    }
}
