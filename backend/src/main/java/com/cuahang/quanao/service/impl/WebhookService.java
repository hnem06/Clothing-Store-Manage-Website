package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.config.PaymentProperties;
import com.cuahang.quanao.entity.Order;
import com.cuahang.quanao.entity.Payment;
import com.cuahang.quanao.enums.OrderStatus;
import com.cuahang.quanao.enums.PaymentMethod;
import com.cuahang.quanao.enums.PaymentStatus;
import com.cuahang.quanao.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Xử lý webhook báo giao dịch ngân hàng: tìm mã đơn trong nội dung chuyển khoản và xác nhận thanh toán. */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final OrderRepository orderRepository;
    private final PaymentProperties paymentProperties;

    // Pattern: DH + 14 chữ số (yyyyMMddHHmmss) + 4 ký tự (UUID) - không dùng dấu gạch vì ngân hàng hay xóa
    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("(DH\\d{14}[A-Z0-9]{4})", Pattern.CASE_INSENSITIVE);

    /** Hợp lệ khi header "signature" đúng chữ ký, hoặc "Authorization: Bearer" đúng token đã cấu hình. */
    public boolean isAuthorized(String signature, String authHeader) {
        return validateSignature(signature) || validateToken(authHeader);
    }

    /**
     * Kiểm tra header "signature" (so sánh thời gian hằng).
     * Chưa cấu hình BANK_WEBHOOK_SIGNATURE → luôn từ chối.
     */
    public boolean validateSignature(String signature) {
        return matches(paymentProperties.getWebhook().getSignature(), signature);
    }

    /**
     * Kiểm tra header "Authorization: Bearer <token>".
     * Chưa cấu hình BANK_WEBHOOK_TOKEN → luôn từ chối (tránh "Bearer " rỗng vượt qua kiểm tra).
     */
    public boolean validateToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        return matches(paymentProperties.getWebhook().getToken(), authHeader.substring(7));
    }

    private static boolean matches(String configured, String received) {
        if (configured == null || configured.isBlank() || received == null) {
            return false;
        }
        return MessageDigest.isEqual(
            configured.getBytes(StandardCharsets.UTF_8),
            received.trim().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Xử lý body webhook: {"status": "success" | true, "transactions" | "data": [{transactionID, amount, description, type, ...}]}.
     * Status khác success/true → bỏ qua cả lô. Mỗi giao dịch tiền vào chứa mã đơn được đối chiếu với đơn chờ thanh toán.
     */
    @Transactional
    @SuppressWarnings("unchecked")
    public void processWebhook(Map<String, Object> payload) {
        Object status = payload.get("status");
        boolean ok = Boolean.TRUE.equals(status)
            || (status instanceof String s && "success".equalsIgnoreCase(s.trim()));
        if (!ok) {
            log.warn("Bank webhook payload has status={}, skipping", status);
            return;
        }
        Object list = payload.containsKey("transactions") ? payload.get("transactions") : payload.get("data");
        if (!(list instanceof List<?> transactions) || transactions.isEmpty()) {
            log.info("No transactions in bank webhook payload");
            return;
        }
        for (Object tx : transactions) {
            if (tx instanceof Map<?, ?> m) {
                processTransaction((Map<String, Object>) m);
            }
        }
    }

    private void processTransaction(Map<String, Object> tx) {
        String type = (String) tx.get("type");
        if (!"IN".equalsIgnoreCase(type)) {
            return; // Only process incoming money
        }

        String description = (String) tx.get("description");
        String amountStr = String.valueOf(tx.get("amount"));
        String transactionId = String.valueOf(tx.get("transactionID"));

        if (description == null || description.isBlank()) {
            log.warn("Transaction {} has empty description, skipping", transactionId);
            return;
        }

        // Extract order code from description
        Matcher matcher = ORDER_CODE_PATTERN.matcher(description);
        if (!matcher.find()) {
            log.info("No order code found in description: {}", description);
            return;
        }

        String orderCode = matcher.group(1).toUpperCase();
        log.info("Found order code {} in transaction {}", orderCode, transactionId);

        Optional<Order> orderOpt = orderRepository.findByOrderCode(orderCode);
        if (orderOpt.isEmpty()) {
            log.warn("Order not found for code: {}", orderCode);
            return;
        }

        Order order = orderOpt.get();

        // Only process orders that are waiting for payment
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            if (order.getStatus() == OrderStatus.CANCELLED) {
                // Tiền về sau khi đơn đã hủy (khách hủy / quá hạn thanh toán) → cửa hàng phải hoàn tiền thủ công
                log.warn("CẦN HOÀN TIỀN: nhận {}đ (giao dịch {}) cho đơn {} đã hủy", amountStr, transactionId, orderCode);
            } else {
                log.info("Order {} is not in PENDING_PAYMENT status (current: {}), skipping", orderCode, order.getStatus());
            }
            return;
        }

        Payment payment = order.getPayment();
        if (payment == null || payment.getMethod() != PaymentMethod.BANK_TRANSFER) {
            log.warn("Order {} doesn't have BANK_TRANSFER payment, skipping", orderCode);
            return;
        }

        // Verify amount matches
        try {
            BigDecimal txAmount = new BigDecimal(amountStr);
            if (txAmount.compareTo(payment.getAmount()) < 0) {
                log.warn("Transaction amount {} is less than order amount {} for order {}",
                    txAmount, payment.getAmount(), orderCode);
                return;
            }
        } catch (NumberFormatException e) {
            log.error("Invalid amount format: {} for transaction {}", amountStr, transactionId);
            return;
        }

        // Update payment
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setTransactionId(transactionId);
        payment.setPaidAt(LocalDateTime.now());

        // Move order to PENDING (confirmed payment, waiting for admin confirmation)
        order.setStatus(OrderStatus.PENDING);

        orderRepository.save(order);
        log.info("Successfully processed payment for order {} (transaction: {})", orderCode, transactionId);
    }
}
