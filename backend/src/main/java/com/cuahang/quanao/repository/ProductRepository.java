package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.Product;
import com.cuahang.quanao.enums.Gender;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySlug(String slug);
    boolean existsBySlug(String slug);
    List<Product> findByIsFeaturedTrueAndIsActiveTrue();
    Page<Product> findByCategoryIdAndIsActiveTrue(Long categoryId, Pageable pageable);

    // Lấy ID sản phẩm bán chạy nhất (tổng quantity từ đơn DELIVERED)
    @Query("SELECT oi.variant.product.id FROM OrderItem oi " +
           "WHERE oi.order.status = com.cuahang.quanao.enums.OrderStatus.DELIVERED " +
           "GROUP BY oi.variant.product.id " +
           "ORDER BY SUM(oi.quantity) DESC")
    List<Long> findBestSellingProductIds(Pageable pageable);

    // Lấy sản phẩm mới nhất (loại trừ danh sách ID)
    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.id NOT IN :excludeIds ORDER BY p.createdAt DESC")
    List<Product> findNewestExcluding(@Param("excludeIds") List<Long> excludeIds, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isActive = true " +
           "AND (:categoryIds IS NULL OR p.category.id IN :categoryIds) " +
           "AND (:gender IS NULL OR p.gender = :gender) " +
           // Lọc theo GIÁ BÁN THỰC (giá khuyến mãi nếu có), đúng với giá khách nhìn thấy
           "AND (:minPrice IS NULL OR COALESCE(p.salePrice, p.basePrice) >= :minPrice) " +
           "AND (:maxPrice IS NULL OR COALESCE(p.salePrice, p.basePrice) <= :maxPrice) " +
           // Từ khóa khớp tên, thương hiệu hoặc mã SKU của một biến thể
           "AND (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "     OR EXISTS (SELECT 1 FROM ProductVariant v WHERE v.product = p AND LOWER(v.sku) LIKE LOWER(CONCAT('%', :keyword, '%'))))")
    Page<Product> filterProducts(
        @Param("categoryIds") List<Long> categoryIds,
        @Param("gender") Gender gender,
        @Param("minPrice") BigDecimal minPrice,
        @Param("maxPrice") BigDecimal maxPrice,
        @Param("keyword") String keyword,
        Pageable pageable
    );

    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.category.id = :categoryId AND p.id != :productId")
    List<Product> findRelatedProducts(@Param("categoryId") Long categoryId, @Param("productId") Long productId, Pageable pageable);

    long countByIsActiveTrue();

    long countByCategoryIdAndIsActiveTrue(Long categoryId);
}
