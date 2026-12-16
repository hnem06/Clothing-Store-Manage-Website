package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.Order;
import com.cuahang.quanao.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    /** Admin tìm đơn theo mã đơn / tên người nhận / SĐT / email khách (kw '%...%' chữ thường), lọc thêm trạng thái. */
    @Query("SELECT o FROM Order o WHERE (:status IS NULL OR o.status = :status) AND (:kw IS NULL "
         + "OR LOWER(o.orderCode) LIKE :kw OR LOWER(o.receiverName) LIKE :kw OR o.receiverPhone LIKE :kw "
         + "OR LOWER(o.user.email) LIKE :kw OR LOWER(o.user.fullName) LIKE :kw)")
    Page<Order> search(@Param("kw") String kw, @Param("status") OrderStatus status, Pageable pageable);

    /** Đơn ở trạng thái status được tạo trước mốc thời gian (dùng để tự hủy đơn chuyển khoản quá hạn). */
    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime before);
    Optional<Order> findByOrderCode(String orderCode);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status = 'DELIVERED' AND o.createdAt BETWEEN :start AND :end")
    BigDecimal calculateRevenue(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    Long countByStatus(@Param("status") OrderStatus status);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.createdAt BETWEEN :start AND :end")
    Long countOrdersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(o) > 0 FROM Order o JOIN o.items i WHERE o.user.id = :userId AND i.variant.product.id = :productId AND o.status = 'DELIVERED'")
    boolean hasUserPurchasedProduct(@Param("userId") Long userId, @Param("productId") Long productId);
}
