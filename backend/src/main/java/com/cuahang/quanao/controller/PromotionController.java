package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.request.PromotionRequest;
import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.PromotionResponse;
import com.cuahang.quanao.dto.response.PromotionValidationResponse;
import com.cuahang.quanao.service.PromotionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Tag(name = "Promotions", description = "Quản lý mã khuyến mãi")
@RestController
@RequestMapping("/api/promotions")
@RequiredArgsConstructor
public class PromotionController {

    private final PromotionService promotionService;

    // Danh sách mã là thông tin nội bộ: khách chỉ được kiểm tra một mã cụ thể qua POST /validate
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<List<PromotionResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(promotionService.getAllPromotions()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<PromotionResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(promotionService.getPromotionById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PromotionResponse>> create(@Valid @RequestBody PromotionRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Tạo khuyến mãi thành công", promotionService.createPromotion(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PromotionResponse>> update(@PathVariable Long id, @Valid @RequestBody PromotionRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Cập nhật khuyến mãi thành công", promotionService.updatePromotion(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        promotionService.deletePromotion(id);
        return ResponseEntity.ok(ApiResponse.success("Xóa khuyến mãi thành công", null));
    }

    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<PromotionValidationResponse>> validate(@RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        BigDecimal subtotal = body.get("subtotal") != null
            ? new BigDecimal(body.get("subtotal").toString())
            : BigDecimal.ZERO;
        return ResponseEntity.ok(ApiResponse.success(promotionService.validatePromotion(code, subtotal)));
    }
}
