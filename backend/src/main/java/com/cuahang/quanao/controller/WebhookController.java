package com.cuahang.quanao.controller;

import com.cuahang.quanao.service.impl.WebhookService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Webhook", description = "Webhook thanh toán Web2M")
@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final WebhookService webhookService;

    /**
     * Web2M webhook endpoint.
     * Receives bank transaction notifications and updates order payment status.
     * Authentication: Bearer Token from Web2M (not JWT).
     */
    @PostMapping("/web2m")
    public ResponseEntity<Map<String, Object>> handleWeb2mWebhook(
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request) {

        String authHeader = request.getHeader("Authorization");

        if (!webhookService.validateToken(authHeader)) {
            log.warn("Invalid webhook token from IP: {}", request.getRemoteAddr());
            return ResponseEntity.status(401)
                .body(Map.of("status", false, "msg", "Unauthorized"));
        }

        try {
            webhookService.processWebhookData(payload);
            return ResponseEntity.ok(Map.of("status", true, "msg", "Ok"));
        } catch (Exception e) {
            log.error("Error processing webhook: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of("status", true, "msg", "Ok"));
        }
    }

    /**
     * Webhook của dịch vụ báo giao dịch ngân hàng (xác thực bằng header "signature").
     * Body: {"status":"success","transactions":[{"transactionID","amount","description","transactionDate","type"}]}.
     * Trả HTTP 200 để bên gửi biết đã nhận.
     */
    @PostMapping("/bank")
    public ResponseEntity<Map<String, Object>> handleBankWebhook(
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request) {
        if (!webhookService.validateSignature(request.getHeader("signature"))) {
            log.warn("Invalid bank webhook signature from IP: {}", request.getRemoteAddr());
            return ResponseEntity.status(401)
                .body(Map.of("status", false, "msg", "Chữ ký không hợp lệ"));
        }
        try {
            webhookService.processBankWebhook(payload);
        } catch (Exception e) {
            log.error("Error processing bank webhook: {}", e.getMessage(), e);
        }
        return ResponseEntity.ok(Map.of("status", true, "msg", "OK"));
    }
}
