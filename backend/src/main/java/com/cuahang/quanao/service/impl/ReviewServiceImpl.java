package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.ReviewRequest;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.dto.response.ReviewResponse;
import com.cuahang.quanao.entity.Product;
import com.cuahang.quanao.entity.Review;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.OrderRepository;
import com.cuahang.quanao.repository.ProductRepository;
import com.cuahang.quanao.repository.ReviewRepository;
import com.cuahang.quanao.service.AuthService;
import com.cuahang.quanao.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final AuthService authService;

    public PagedResponse<ReviewResponse> getProductReviews(Long productId, int page, int size) {
        Page<Review> reviewPage = reviewRepository.findByProductIdAndIsApprovedTrue(productId,
            PageRequest.of(page, size, Sort.by("createdAt").descending()));
        List<ReviewResponse> content = reviewPage.getContent().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return new PagedResponse<>(content, reviewPage.getNumber(), reviewPage.getSize(),
            reviewPage.getTotalElements(), reviewPage.getTotalPages(), reviewPage.isLast());
    }

    public PagedResponse<ReviewResponse> getAllReviews(int page, int size) {
        return searchReviews(null, null, page, size);
    }

    public PagedResponse<ReviewResponse> searchReviews(String keyword, Boolean approved, int page, int size) {
        Page<Review> reviewPage = reviewRepository.search(com.cuahang.quanao.util.SearchUtil.likePattern(keyword), approved,
            PageRequest.of(page, size, Sort.by("createdAt").descending()));
        List<ReviewResponse> content = reviewPage.getContent().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return new PagedResponse<>(content, reviewPage.getNumber(), reviewPage.getSize(),
            reviewPage.getTotalElements(), reviewPage.getTotalPages(), reviewPage.isLast());
    }

    public boolean canReview(Long productId) {
        try {
            User user = authService.getCurrentUser();
            boolean hasPurchased = orderRepository.hasUserPurchasedProduct(user.getId(), productId);
            boolean hasReviewed = reviewRepository.existsByProductIdAndUserId(productId, user.getId());
            return hasPurchased && !hasReviewed;
        } catch (Exception e) {
            return false;
        }
    }

    @Transactional
    public ReviewResponse createReview(Long productId, ReviewRequest request) {
        User user = authService.getCurrentUser();
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", productId));

        if (reviewRepository.existsByProductIdAndUserId(productId, user.getId())) {
            throw new BadRequestException("Bạn đã đánh giá sản phẩm này rồi");
        }

        if (!orderRepository.hasUserPurchasedProduct(user.getId(), productId)) {
            throw new BadRequestException("Bạn cần mua sản phẩm này trước khi đánh giá");
        }

        Review review = Review.builder()
            .product(product)
            .user(user)
            .rating(request.rating())
            .comment(request.comment())
            .isApproved(true)
            .build();

        review = reviewRepository.save(review);
        return toResponse(review);
    }

    @Transactional
    public ReviewResponse updateReview(Long id, ReviewRequest request) {
        User user = authService.getCurrentUser();
        Review review = reviewRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đánh giá", id));

        if (!review.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Bạn không có quyền sửa đánh giá này");
        }

        review.setRating(request.rating());
        review.setComment(request.comment());
        review.setIsApproved(false); // Reset approval on edit
        review = reviewRepository.save(review);
        return toResponse(review);
    }

    @Transactional
    public void deleteReview(Long id) {
        User user = authService.getCurrentUser();
        Review review = reviewRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đánh giá", id));

        // Chủ đánh giá tự xóa được; quản trị viên / nhân viên xóa được mọi đánh giá (kiểm duyệt nội dung)
        boolean isStaff = user.getRole() == com.cuahang.quanao.enums.Role.ADMIN
            || user.getRole() == com.cuahang.quanao.enums.Role.STAFF;
        if (!isStaff && !review.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Bạn không có quyền xóa đánh giá này");
        }

        reviewRepository.delete(review);
    }

    @Transactional
    public ReviewResponse approveReview(Long id) {
        Review review = reviewRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đánh giá", id));
        review.setIsApproved(true);
        review = reviewRepository.save(review);
        return toResponse(review);
    }

    @Transactional
    public ReviewResponse rejectReview(Long id) {
        Review review = reviewRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đánh giá", id));
        review.setIsApproved(false);
        review = reviewRepository.save(review);
        return toResponse(review);
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
            review.getId(),
            review.getRating(),
            review.getComment(),
            review.getIsApproved(),
            review.getUser() != null ? review.getUser().getFullName() : null,
            review.getUser() != null ? review.getUser().getEmail() : null,
            review.getProduct() != null ? review.getProduct().getId() : null,
            review.getProduct() != null ? review.getProduct().getName() : null,
            review.getCreatedAt()
        );
    }
}
