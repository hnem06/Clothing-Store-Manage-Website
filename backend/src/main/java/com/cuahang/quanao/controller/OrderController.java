package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.request.OrderRequest;
import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.OrderResponse;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.OrderStatus;
import com.cuahang.quanao.enums.PaymentMethod;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.service.AuthService;
import com.cuahang.quanao.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Orders", description = "Đặt hàng, quản lý đơn hàng, cập nhật trạng thái")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final AuthService authService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(@Valid @RequestBody OrderRequest request) {
        User user = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success("Đặt hàng thành công", orderService.placeOrder(user, request)));
    }

    @GetMapping("/my-orders")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getMyOrders() {
        User user = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(orderService.getMyOrders(user.getId())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<PagedResponse<OrderResponse>>> getAll(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        OrderStatus s = status != null && !status.isBlank() ? OrderStatus.valueOf(status) : null;
        return ResponseEntity.ok(ApiResponse.success(orderService.searchOrders(keyword, s, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getById(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderForUser(id, user)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        if (body == null || body.get("status") == null) {
            throw new BadRequestException("Thiếu trạng thái mới");
        }
        OrderStatus newStatus = OrderStatus.valueOf(body.get("status"));
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái thành công", orderService.updateStatus(id, newStatus)));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        User user = authService.getCurrentUser();
        String cancelReason = body != null ? body.get("cancelReason") : null;
        return ResponseEntity.ok(ApiResponse.success("Hủy đơn hàng thành công", orderService.cancelOrder(id, user, cancelReason)));
    }

    @PatchMapping("/{id}/payment-method")
    public ResponseEntity<ApiResponse<OrderResponse>> changePaymentMethod(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        User user = authService.getCurrentUser();
        if (body == null || body.get("method") == null) {
            throw new BadRequestException("Thiếu phương thức thanh toán");
        }
        PaymentMethod newMethod = PaymentMethod.valueOf(body.get("method"));
        return ResponseEntity.ok(ApiResponse.success("Đổi phương thức thanh toán thành công",
            orderService.changePaymentMethod(id, user, newMethod)));
    }

    @GetMapping("/{id}/bank-info")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getBankInfo(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(orderService.getBankInfo(id, user)));
    }
}

