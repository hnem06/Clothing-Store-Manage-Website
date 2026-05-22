package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.response.WishlistItemResponse;
import com.cuahang.quanao.entity.Product;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.entity.WishlistItem;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.ProductRepository;
import com.cuahang.quanao.repository.WishlistItemRepository;
import com.cuahang.quanao.service.AuthService;
import com.cuahang.quanao.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WishlistServiceImpl implements WishlistService {

    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;
    private final AuthService authService;

    public List<WishlistItemResponse> getMyWishlist() {
        User user = authService.getCurrentUser();
        return wishlistItemRepository.findByUserId(user.getId()).stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public WishlistItemResponse addToWishlist(Long productId) {
        User user = authService.getCurrentUser();
        if (wishlistItemRepository.existsByUserIdAndProductId(user.getId(), productId)) {
            throw new BadRequestException("Sản phẩm đã có trong danh sách yêu thích");
        }
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", productId));
        WishlistItem item = WishlistItem.builder()
            .user(user)
            .product(product)
            .build();
        item = wishlistItemRepository.save(item);
        return toResponse(item);
    }

    @Transactional
    public void removeFromWishlist(Long productId) {
        User user = authService.getCurrentUser();
        wishlistItemRepository.deleteByUserIdAndProductId(user.getId(), productId);
    }

    private WishlistItemResponse toResponse(WishlistItem item) {
        Product p = item.getProduct();
        String imageUrl = p.getImages() != null && !p.getImages().isEmpty()
            ? p.getImages().get(0).getImageUrl() : null;
        return new WishlistItemResponse(
            item.getId(),
            p.getId(),
            p.getName(),
            p.getSlug(),
            imageUrl,
            p.getBasePrice(),
            p.getSalePrice(),
            item.getCreatedAt()
        );
    }
}
