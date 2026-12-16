package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.config.Web2mProperties;
import com.cuahang.quanao.entity.Order;
import com.cuahang.quanao.entity.Payment;
import com.cuahang.quanao.enums.OrderStatus;
import com.cuahang.quanao.enums.PaymentMethod;
import com.cuahang.quanao.enums.PaymentStatus;
import com.cuahang.quanao.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final OrderRepository orderRepository;
    private final Web2mProperties web2mProperties;

    // Chữ ký (API Signature) của dịch vụ báo giao dịch ngân hàng mới, gửi trong header "signature"
    @Value("${bank-webhook.signature:}")
    private String bankWebhookSignature;

    // Pattern: DH + 14 chữ số (yyyyMMddHHmmss) + 4 ký tự (UUID) - không dùng dấu gạch vì ngân hàng hay xóa
    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("(DH\\d{14}[A-Z0-9]{4})", Pattern.CASE_INSENSITIVE);

    /**
     * Validate the Bearer token from Web2M webhook request.
     */
    public boolean validateToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return false;
        }
        String configured = web2mProperties.getToken();
        // Chưa cấu hình WEB2M_TOKEN → từ chối mọi webhook (tránh "Bearer " rỗng vượt qua kiểm tra)
        if (configured == null || configured.isBlank()) {
            return false;
        }
        String token = authHeader.substring(7).trim();
        return java.security.MessageDigest.isEqual(
            configured.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Kiểm tra header "signature" của dịch vụ báo giao dịch ngân hàng (so sánh thời gian hằng).
     * Chưa cấu hình BANK_WEBHOOK_SIGNATURE → từ chối mọi request.
     */
    public boolean validateSignature(String signature) {
        if (bankWebhookSignature == null || bankWebhookSignature.isBlank() || signature == null) {
            return false;
        }
        return java.security.MessageDigest.isEqual(
            bankWebhookSignature.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            signature.trim().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Xử lý webhook dạng {"status":"success","transactions":[{transactionID, amount, description, type, ...}]}.
     * Mỗi giao dịch dùng chung quy tắc xác nhận với Web2M.
     */
    @Transactional
    @SuppressWarnings("unchecked")
    public void processBankWebhook(Map<String, Object> payload) {
        Object status = payload.get("status");
        boolean ok = Boolean.TRUE.equals(status)
            || (status instanceof String s && "success".equalsIgnoreCase(s.trim()));
        if (!ok) {
            log.warn("Bank webhook payload has status={}, skipping", status);
            return;
        }
        Object list = payload.get("transactions");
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

    /**
     * Process incoming webhook data from Web2M.
     * Matches transactions to pending payment orders by order code in description.
     */
    @Transactional
    @SuppressWarnings("unchecked")
    public void processWebhookData(Map<String, Object> payload) {
        Object statusObj = payload.get("status");
        if (statusObj == null || !Boolean.TRUE.equals(statusObj)) {
            log.warn("Webhook payload has status=false or missing, skipping");
            return;
        }

        List<Map<String, Object>> transactions = (List<Map<String, Object>>) payload.get("data");
        if (transactions == null || transactions.isEmpty()) {
            log.info("No transactions in webhook payload");
            return;
        }

        for (Map<String, Object> tx : transactions) {
            processTransaction(tx);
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
        String web2mId = String.valueOf(tx.containsKey("id") ? tx.get("id") : tx.get("transactionID"));

        if (description == null || description.isBlank()) {
            log.warn("Transaction {} has empty description, skipping", web2mId);
            return;
        }

        // Extract order code from description
        Matcher matcher = ORDER_CODE_PATTERN.matcher(description);
        if (!matcher.find()) {
            log.info("No order code found in description: {}", description);
            return;
        }

        String orderCode = matcher.group(1).toUpperCase();
        log.info("Found order code {} in transaction {}", orderCode, web2mId);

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
            log.error("Invalid amount format: {} for transaction {}", amountStr, web2mId);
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
