package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Page<Review> findByProductIdAndIsApprovedTrue(Long productId, Pageable pageable);
    boolean existsByProductIdAndUserId(Long productId, Long userId);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.product.id = :productId AND r.isApproved = true")
    Double getAverageRating(@Param("productId") Long productId);

    long countByProductIdAndIsApprovedTrue(Long productId);

    /** Tìm đánh giá theo sản phẩm / người viết / nội dung (kw '%...%' chữ thường) và trạng thái duyệt. */
    @Query("SELECT r FROM Review r WHERE (:approved IS NULL OR r.isApproved = :approved) AND (:kw IS NULL "
         + "OR LOWER(r.product.name) LIKE :kw OR LOWER(r.user.fullName) LIKE :kw OR LOWER(r.user.email) LIKE :kw "
         + "OR LOWER(r.comment) LIKE :kw)")
    Page<Review> search(@Param("kw") String kw, @Param("approved") Boolean approved, Pageable pageable);
}
