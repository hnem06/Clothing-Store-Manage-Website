package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.CartItemRequest;
import com.cuahang.quanao.dto.response.CartResponse;
import com.cuahang.quanao.entity.User;

public interface CartService {
    CartResponse getCart(User user);
    CartResponse addToCart(User user, CartItemRequest request);
    CartResponse updateQuantity(User user, Long itemId, int quantity);
    void removeItem(User user, Long itemId);
    void clearCart(User user);
}
