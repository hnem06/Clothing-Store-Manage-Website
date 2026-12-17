package com.cuahang.quanao.controller;

import com.cuahang.quanao.service.impl.WebhookService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Webhook", description = "Webhook báo giao dịch ngân hàng (thanh toán chuyển khoản)")
@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final WebhookService webhookService;

    /**
     * Webhook báo giao dịch ngân hàng: dịch vụ theo dõi tài khoản gọi vào mỗi khi có tiền vào.
     * Xác thực bằng header "signature" (chữ ký API) hoặc "Authorization: Bearer <token>".
     * Body: {"status": "success" | true, "transactions" | "data": [{transactionID, amount, description, type, ...}]}.
     * Đã xác thực thì luôn trả HTTP 200 để bên gửi biết đã nhận.
     */
    @PostMapping("/bank")
    public ResponseEntity<Map<String, Object>> handleBankWebhook(
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request) {
        if (!webhookService.isAuthorized(request.getHeader("signature"), request.getHeader("Authorization"))) {
            log.warn("Invalid bank webhook credentials from IP: {}", request.getRemoteAddr());
            return ResponseEntity.status(401)
                .body(Map.of("status", false, "msg", "Chữ ký hoặc token không hợp lệ"));
        }
        try {
            webhookService.processWebhook(payload);
        } catch (Exception e) {
            log.error("Error processing bank webhook: {}", e.getMessage(), e);
        }
        return ResponseEntity.ok(Map.of("status", true, "msg", "OK"));
    }
}
