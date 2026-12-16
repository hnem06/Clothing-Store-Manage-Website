package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.InventoryRequest;
import com.cuahang.quanao.dto.response.InventoryLogResponse;
import com.cuahang.quanao.dto.response.PagedResponse;

import java.util.List;

public interface InventoryService {
    PagedResponse<InventoryLogResponse> getInventoryLogs(int page, int size);
    /** Tìm phiếu kho theo SKU / tên sản phẩm / ghi chú và loại phiếu. */
    PagedResponse<InventoryLogResponse> searchInventoryLogs(String keyword, com.cuahang.quanao.enums.InventoryType type, int page, int size);
    List<InventoryLogResponse> getLowStockProducts(int threshold);
    InventoryLogResponse createInventoryLog(InventoryRequest request);
}
