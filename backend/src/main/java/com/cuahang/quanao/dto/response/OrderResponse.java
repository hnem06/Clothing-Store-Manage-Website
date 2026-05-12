package com.cuahang.quanao.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
    Long id, String orderCode, String receiverName, String receiverPhone,
    String shippingAddress, BigDecimal subtotal, BigDecimal shippingFee,
    BigDecimal discountAmount, BigDecimal totalAmount, String status,
    String note, String cancelReason, List<OrderItemResponse> items, PaymentResponse payment,
    String customerName, String customerEmail, LocalDateTime createdAt,
    BigDecimal refundAmount
) {
    public record OrderItemResponse(
        Long id, String productName, String size, String color,
        Integer quantity, BigDecimal unitPrice, BigDecimal totalPrice,
        Long productId, String productSlug, String imageUrl
    ) {}
    public record PaymentResponse(String method, String status, BigDecimal amount, String transactionId) {}
}
