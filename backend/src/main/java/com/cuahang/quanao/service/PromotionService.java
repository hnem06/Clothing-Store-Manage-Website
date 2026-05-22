package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.PromotionRequest;
import com.cuahang.quanao.dto.response.PromotionResponse;
import com.cuahang.quanao.dto.response.PromotionValidationResponse;

import java.math.BigDecimal;
import java.util.List;

public interface PromotionService {
    List<PromotionResponse> getAllPromotions();
    PromotionResponse getPromotionById(Long id);
    PromotionResponse createPromotion(PromotionRequest request);
    PromotionResponse updatePromotion(Long id, PromotionRequest request);
    void deletePromotion(Long id);
    PromotionValidationResponse validatePromotion(String code, BigDecimal subtotal);
}
