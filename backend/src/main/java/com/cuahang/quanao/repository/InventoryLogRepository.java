package com.cuahang.quanao.repository;

import com.cuahang.quanao.entity.InventoryLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.cuahang.quanao.enums.InventoryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryLogRepository extends JpaRepository<InventoryLog, Long> {
    Page<InventoryLog> findByVariantIdOrderByCreatedAtDesc(Long variantId, Pageable pageable);

    /** Tìm phiếu kho theo SKU / tên sản phẩm / ghi chú (kw đã ở dạng '%từ khóa%' chữ thường) và loại phiếu. */
    @Query("SELECT l FROM InventoryLog l WHERE (:type IS NULL OR l.type = :type) AND (:kw IS NULL "
         + "OR LOWER(l.variant.sku) LIKE :kw OR LOWER(l.variant.product.name) LIKE :kw OR LOWER(l.note) LIKE :kw)")
    Page<InventoryLog> search(@Param("kw") String kw, @Param("type") InventoryType type, Pageable pageable);
}
