package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.InventoryRequest;
import com.cuahang.quanao.dto.response.InventoryLogResponse;
import com.cuahang.quanao.dto.response.PagedResponse;

import java.util.List;

public interface InventoryService {
    PagedResponse<InventoryLogResponse> getInventoryLogs(int page, int size);
    List<InventoryLogResponse> getLowStockProducts(int threshold);
    InventoryLogResponse createInventoryLog(InventoryRequest request);
}
