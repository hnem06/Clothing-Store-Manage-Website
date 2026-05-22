package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.CartItemRequest;
import com.cuahang.quanao.dto.response.CartResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.CartItemRepository;
import com.cuahang.quanao.repository.ProductVariantRepository;
import com.cuahang.quanao.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;

    public CartResponse getCart(User user) {
        List<CartItem> items = cartItemRepository.findByUserId(user.getId());
        return buildCartResponse(items);
    }

    @Transactional
    public CartResponse addToCart(User user, CartItemRequest request) {
        ProductVariant variant = variantRepository.findById(request.variantId())
            .orElseThrow(() -> new ResourceNotFoundException("Biến thể sản phẩm", request.variantId()));

        Optional<CartItem> existing = cartItemRepository.findByUserIdAndVariantId(user.getId(), request.variantId());
        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + request.quantity());
            cartItemRepository.save(item);
        } else {
            CartItem item = CartItem.builder()
                .user(user).variant(variant).quantity(request.quantity()).build();
            cartItemRepository.save(item);
        }
        return getCart(user);
    }

    @Transactional
    public CartResponse updateQuantity(User user, Long itemId, int quantity) {
        CartItem item = cartItemRepository.findById(itemId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart item", itemId));
        if (quantity <= 0) {
            cartItemRepository.delete(item);
        } else {
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }
        return getCart(user);
    }

    @Transactional
    public void removeItem(Long itemId) {
        cartItemRepository.deleteById(itemId);
    }

    @Transactional
    public void clearCart(User user) {
        cartItemRepository.deleteByUserId(user.getId());
    }

    private CartResponse buildCartResponse(List<CartItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        List<CartResponse.CartItemResponse> responseItems = items.stream().map(item -> {
            ProductVariant v = item.getVariant();
            Product p = v.getProduct();
            BigDecimal unitPrice = p.getSalePrice() != null ? p.getSalePrice() : p.getBasePrice();
            unitPrice = unitPrice.add(v.getPriceAdjustment());
            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));

            String imageUrl = p.getImages() != null && !p.getImages().isEmpty()
                ? p.getImages().get(0).getImageUrl() : null;

            return new CartResponse.CartItemResponse(
                item.getId(), v.getId(), p.getName(), p.getSlug(),
                v.getSize(), v.getColor(), imageUrl,
                unitPrice, item.getQuantity(), itemTotal, v.getStockQuantity()
            );
        }).toList();

        BigDecimal totalAmount = responseItems.stream()
            .map(CartResponse.CartItemResponse::totalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalItems = responseItems.stream().mapToInt(CartResponse.CartItemResponse::quantity).sum();

        return new CartResponse(responseItems, totalAmount, totalItems);
    }
}
