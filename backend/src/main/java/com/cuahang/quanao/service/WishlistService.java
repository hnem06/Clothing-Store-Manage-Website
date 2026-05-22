package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.response.WishlistItemResponse;

import java.util.List;

public interface WishlistService {
    List<WishlistItemResponse> getMyWishlist();
    WishlistItemResponse addToWishlist(Long productId);
    void removeFromWishlist(Long productId);
}
