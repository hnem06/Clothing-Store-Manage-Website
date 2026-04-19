package com.cuahang.quanao.entity;

import com.cuahang.quanao.enums.ProductSize;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_variants", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"product_id", "size", "color"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductVariant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductSize size;

    @Column(nullable = false)
    private String color;

    @Column(name = "color_code")
    private String colorCode;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(name = "price_adjustment", precision = 12, scale = 0)
    private BigDecimal priceAdjustment = BigDecimal.ZERO;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity = 0;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (priceAdjustment == null) priceAdjustment = BigDecimal.ZERO;
        if (stockQuantity == null) stockQuantity = 0;
        if (isActive == null) isActive = true;
    }
}
