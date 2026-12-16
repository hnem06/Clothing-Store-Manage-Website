package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.ProductVariant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    List<ProductVariant> findByProductId(Long productId);
    Optional<ProductVariant> findBySku(String sku);
    List<ProductVariant> findByStockQuantityLessThan(int threshold);

    /** Cảnh báo sắp hết hàng: chỉ biến thể còn bán của sản phẩm còn bán. */
    @Query("SELECT v FROM ProductVariant v WHERE v.stockQuantity < :threshold AND v.isActive = true AND v.product.isActive = true ORDER BY v.stockQuantity ASC")
    List<ProductVariant> findLowStockActive(@Param("threshold") int threshold);

    /**
     * Đọc biến thể và KHÓA dòng (SELECT ... FOR UPDATE) tới hết giao dịch đặt hàng:
     * hai khách cùng mua món cuối cùng thì người sau phải chờ, đọc lại tồn kho mới → không bán vượt tồn.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("DELETE FROM ProductVariant v WHERE v.product.id = :productId")
    void deleteByProductIdJpql(Long productId);
}
