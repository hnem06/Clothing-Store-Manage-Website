package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.ReviewRequest;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.dto.response.ReviewResponse;

public interface ReviewService {
    PagedResponse<ReviewResponse> getProductReviews(Long productId, int page, int size);
    PagedResponse<ReviewResponse> getAllReviews(int page, int size);
    /** Admin tìm đánh giá theo sản phẩm / người viết / nội dung và trạng thái duyệt (null = tất cả). */
    PagedResponse<ReviewResponse> searchReviews(String keyword, Boolean approved, int page, int size);
    boolean canReview(Long productId);
    ReviewResponse createReview(Long productId, ReviewRequest request);
    ReviewResponse updateReview(Long id, ReviewRequest request);
    void deleteReview(Long id);
    ReviewResponse approveReview(Long id);
    ReviewResponse rejectReview(Long id);
}
