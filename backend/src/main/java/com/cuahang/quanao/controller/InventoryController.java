package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.request.InventoryRequest;
import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.InventoryLogResponse;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@Tag(name = "Inventory", description = "Quản lý kho hàng, nhập/xuất tồn kho")
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<PagedResponse<InventoryLogResponse>>> getLogs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        com.cuahang.quanao.enums.InventoryType t = type != null && !type.isBlank()
            ? com.cuahang.quanao.enums.InventoryType.valueOf(type) : null;
        return ResponseEntity.ok(ApiResponse.success(inventoryService.searchInventoryLogs(keyword, t, page, size)));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<List<InventoryLogResponse>>> getLowStock(
            @RequestParam(defaultValue = "10") int threshold) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getLowStockProducts(threshold)));
    }

    @PostMapping("/logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<InventoryLogResponse>> createLog(@Valid @RequestBody InventoryRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Ghi nhận thành công", inventoryService.createInventoryLog(request)));
    }
}
