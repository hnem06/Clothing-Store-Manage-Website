package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.InventoryRequest;
import com.cuahang.quanao.dto.response.InventoryLogResponse;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.entity.InventoryLog;
import com.cuahang.quanao.entity.ProductVariant;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.InventoryType;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.InventoryLogRepository;
import com.cuahang.quanao.repository.ProductVariantRepository;
import com.cuahang.quanao.service.AuthService;
import com.cuahang.quanao.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryLogRepository inventoryLogRepository;
    private final ProductVariantRepository variantRepository;
    private final AuthService authService;

    public PagedResponse<InventoryLogResponse> getInventoryLogs(int page, int size) {
        return searchInventoryLogs(null, null, page, size);
    }

    public PagedResponse<InventoryLogResponse> searchInventoryLogs(String keyword, InventoryType type, int page, int size) {
        Page<InventoryLog> logPage = inventoryLogRepository.search(com.cuahang.quanao.util.SearchUtil.likePattern(keyword),
            type, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        List<InventoryLogResponse> content = logPage.getContent().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return new PagedResponse<>(content, logPage.getNumber(), logPage.getSize(),
            logPage.getTotalElements(), logPage.getTotalPages(), logPage.isLast());
    }

    public List<InventoryLogResponse> getLowStockProducts(int threshold) {
        List<ProductVariant> lowStock = variantRepository.findLowStockActive(threshold);
        return lowStock.stream().map(v -> new InventoryLogResponse(
            null, null, null, null,
            v.getId(), v.getSku(),
            v.getProduct() != null ? v.getProduct().getName() : null,
            v.getSize(), v.getColor(), v.getStockQuantity(),
            null, null
        )).collect(Collectors.toList());
    }

    @Transactional
    public InventoryLogResponse createInventoryLog(InventoryRequest request) {
        User user = authService.getCurrentUser();
        ProductVariant variant = variantRepository.findById(request.variantId())
            .orElseThrow(() -> new ResourceNotFoundException("Biến thể sản phẩm", request.variantId()));

        int newQuantity = variant.getStockQuantity();
        switch (request.type()) {
            case IMPORT:
                newQuantity += request.quantity();
                break;
            case EXPORT:
                if (variant.getStockQuantity() < request.quantity()) {
                    throw new BadRequestException("Tồn kho không đủ để xuất " + request.quantity() + " sản phẩm");
                }
                newQuantity -= request.quantity();
                break;
            case ADJUSTMENT:
                newQuantity = request.quantity();
                break;
            case RETURN:
                newQuantity += request.quantity();
                break;
        }

        variant.setStockQuantity(newQuantity);
        variantRepository.save(variant);

        InventoryLog log = InventoryLog.builder()
            .variant(variant)
            .type(request.type())
            .quantity(request.quantity())
            .note(request.note())
            .createdBy(user)
            .build();

        log = inventoryLogRepository.save(log);
        return toResponse(log);
    }

    private InventoryLogResponse toResponse(InventoryLog log) {
        ProductVariant v = log.getVariant();
        return new InventoryLogResponse(
            log.getId(),
            log.getType(),
            log.getQuantity(),
            log.getNote(),
            v != null ? v.getId() : null,
            v != null ? v.getSku() : null,
            v != null && v.getProduct() != null ? v.getProduct().getName() : null,
            v != null ? v.getSize() : null,
            v != null ? v.getColor() : null,
            v != null ? v.getStockQuantity() : null,
            log.getCreatedBy() != null ? log.getCreatedBy().getFullName() : null,
            log.getCreatedAt()
        );
    }
}
