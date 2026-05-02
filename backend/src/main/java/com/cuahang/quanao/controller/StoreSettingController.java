package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.request.StoreSettingRequest;
import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.StoreSettingResponse;
import com.cuahang.quanao.service.StoreSettingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Settings", description = "Cài đặt cửa hàng (địa chỉ, hotline, MXH)")
@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class StoreSettingController {

    private final StoreSettingService storeSettingService;

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<StoreSettingResponse>> getSettings() {
        return ResponseEntity.ok(ApiResponse.success("Lấy cài đặt thành công", storeSettingService.getSettings()));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StoreSettingResponse>> updateSettings(@Valid @RequestBody StoreSettingRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Cập nhật cài đặt thành công", storeSettingService.updateSettings(request)));
    }
}
