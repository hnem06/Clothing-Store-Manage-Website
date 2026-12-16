package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.PromotionRequest;
import com.cuahang.quanao.dto.response.PromotionResponse;
import com.cuahang.quanao.dto.response.PromotionValidationResponse;
import com.cuahang.quanao.entity.Product;
import com.cuahang.quanao.entity.Promotion;
import com.cuahang.quanao.enums.DiscountType;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.ProductRepository;
import com.cuahang.quanao.repository.PromotionRepository;
import com.cuahang.quanao.service.PromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PromotionServiceImpl implements PromotionService {

    private final PromotionRepository promotionRepository;
    private final ProductRepository productRepository;

    public List<PromotionResponse> getAllPromotions() {
        return promotionRepository.findAll().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    public PromotionResponse getPromotionById(Long id) {
        Promotion promotion = promotionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Khuyến mãi", id));
        return toResponse(promotion);
    }

    @Transactional
    public PromotionResponse createPromotion(PromotionRequest request) {
        if (promotionRepository.existsByCode(request.code().toUpperCase())) {
            throw new BadRequestException("Mã khuyến mãi đã tồn tại");
        }
        validateRequest(request);

        Promotion promotion = Promotion.builder()
            .code(request.code().toUpperCase().trim())
            .name(request.name().trim())
            .description(request.description())
            .discountType(request.discountType())
            .discountValue(request.discountValue())
            .minOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : BigDecimal.ZERO)
            .maxDiscount(request.maxDiscount())
            .usageLimit(request.usageLimit())
            .usedCount(0)
            .startDate(request.startDate())
            .endDate(request.endDate())
            .isActive(request.isActive() != null ? request.isActive() : true)
            .build();

        if (request.productIds() != null && !request.productIds().isEmpty()) {
            List<Product> products = productRepository.findAllById(request.productIds());
            promotion.setProducts(products);
        }

        promotion = promotionRepository.save(promotion);
        return toResponse(promotion);
    }

    @Transactional
    public PromotionResponse updatePromotion(Long id, PromotionRequest request) {
        Promotion promotion = promotionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Khuyến mãi", id));

        if (!promotion.getCode().equalsIgnoreCase(request.code()) && promotionRepository.existsByCode(request.code().toUpperCase())) {
            throw new BadRequestException("Mã khuyến mãi đã tồn tại");
        }
        validateRequest(request);

        promotion.setCode(request.code().toUpperCase().trim());
        promotion.setName(request.name().trim());
        promotion.setDescription(request.description());
        promotion.setDiscountType(request.discountType());
        promotion.setDiscountValue(request.discountValue());
        promotion.setMinOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : BigDecimal.ZERO);
        promotion.setMaxDiscount(request.maxDiscount());
        promotion.setUsageLimit(request.usageLimit());
        promotion.setStartDate(request.startDate());
        promotion.setEndDate(request.endDate());
        if (request.isActive() != null) {
            promotion.setIsActive(request.isActive());
        }

        if (request.productIds() != null) {
            List<Product> products = productRepository.findAllById(request.productIds());
            promotion.setProducts(products);
        }

        promotion = promotionRepository.save(promotion);
        return toResponse(promotion);
    }

    @Transactional
    public void deletePromotion(Long id) {
        Promotion promotion = promotionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Khuyến mãi", id));
        promotion.setIsActive(false);
        promotionRepository.save(promotion);
    }

    public PromotionValidationResponse validatePromotion(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) {
            return new PromotionValidationResponse(false, "Vui lòng nhập mã khuyến mãi", null, null, BigDecimal.ZERO);
        }

        Promotion promotion = promotionRepository.findByCode(code.toUpperCase().trim()).orElse(null);
        if (promotion == null) {
            return new PromotionValidationResponse(false, "Mã khuyến mãi không tồn tại", null, null, BigDecimal.ZERO);
        }

        // Dùng chung bộ quy tắc với lúc đặt hàng (OrderServiceImpl.promotionProblem) → không bao giờ lệch nhau
        String problem = OrderServiceImpl.promotionProblem(promotion, subtotal, LocalDateTime.now());
        if (problem != null) {
            return new PromotionValidationResponse(false, problem, code, promotion.getName(), BigDecimal.ZERO);
        }



        BigDecimal discount = calculateDiscount(promotion, subtotal);
        return new PromotionValidationResponse(true, "Áp dụng thành công", code, promotion.getName(), discount);
    }

    /** Dùng chung công thức với lúc đặt hàng để số tiền giảm hiển thị ở Checkout khớp với hóa đơn. */
    public BigDecimal calculateDiscount(Promotion promotion, BigDecimal subtotal) {
        return OrderServiceImpl.calculateDiscount(promotion, subtotal);
    }

    /** Kiểm tra nghiệp vụ chung cho tạo/sửa mã khuyến mãi. */
    private void validateRequest(PromotionRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BadRequestException("Ngày kết thúc phải sau ngày bắt đầu");
        }
        if (request.discountValue().signum() <= 0) {
            throw new BadRequestException("Giá trị giảm phải lớn hơn 0");
        }
        if (request.discountType() == DiscountType.PERCENTAGE
                && request.discountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Giảm theo phần trăm không được vượt quá 100%");
        }
        if (request.usageLimit() != null && request.usageLimit() < 1) {
            throw new BadRequestException("Số lượt sử dụng tối thiểu là 1");
        }
    }

    private PromotionResponse toResponse(Promotion promotion) {
        List<Long> productIds = promotion.getProducts() != null
            ? promotion.getProducts().stream().map(Product::getId).toList()
            : List.of();
        return new PromotionResponse(
            promotion.getId(),
            promotion.getCode(),
            promotion.getName(),
            promotion.getDescription(),
            promotion.getDiscountType(),
            promotion.getDiscountValue(),
            promotion.getMinOrderAmount(),
            promotion.getMaxDiscount(),
            promotion.getUsageLimit(),
            promotion.getUsedCount(),
            promotion.getStartDate(),
            promotion.getEndDate(),
            promotion.getIsActive(),
            productIds,
            promotion.getCreatedAt()
        );
    }
}
