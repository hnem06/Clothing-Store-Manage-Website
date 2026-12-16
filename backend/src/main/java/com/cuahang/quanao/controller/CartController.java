package com.cuahang.quanao.controller;

import com.cuahang.quanao.dto.request.CartItemRequest;
import com.cuahang.quanao.dto.response.ApiResponse;
import com.cuahang.quanao.dto.response.CartResponse;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.service.AuthService;
import com.cuahang.quanao.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Cart", description = "Giỏ hàng — thêm, sửa, xóa sản phẩm")
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final AuthService authService;

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart() {
        User user = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success(cartService.getCart(user)));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(@Valid @RequestBody CartItemRequest request) {
        User user = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success("Đã thêm vào giỏ hàng", cartService.addToCart(user, request)));
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        User user = authService.getCurrentUser();
        Integer quantity = body.get("quantity");
        if (quantity == null) {
            throw new BadRequestException("Thiếu số lượng");
        }
        return ResponseEntity.ok(ApiResponse.success(cartService.updateQuantity(user, id, quantity)));
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<ApiResponse<Void>> removeItem(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        cartService.removeItem(user, id);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa khỏi giỏ hàng", null));
    }

    @DeleteMapping("/clear")
    public ResponseEntity<ApiResponse<Void>> clearCart() {
        User user = authService.getCurrentUser();
        cartService.clearCart(user);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa toàn bộ giỏ hàng", null));
    }
}
