# 🏬 Hệ Thống Quản Lý & Bán Quần Áo Online

> **Mục tiêu**: Xây dựng web application quản lý cửa hàng quần áo với đầy đủ chức năng: quản lý sản phẩm, đơn hàng, khách hàng, kho hàng, khuyến mãi, thống kê doanh thu, và giao diện mua sắm cho khách hàng.

---

## 📋 Tổng Quan Công Nghệ

| Layer | Technology | Version |
|-------|-----------|---------|
| **Backend** | Java + Spring Boot | Java 17, Spring Boot 3.2+ |
| **Frontend** | React + Vite | React 18, Vite 5 |
| **Database** | MySQL | 8.0+ |
| **ORM** | Spring Data JPA (Hibernate) | - |
| **Authentication** | Spring Security + JWT | - |
| **API Docs** | Swagger/OpenAPI 3.0 | - |
| **Build Tool** | Maven | - |
| **UI Library** | Ant Design (antd) | 5.x |

---

## 🗄️ Cơ Sở Dữ Liệu MySQL — Phân Tích Chi Tiết

### Sơ Đồ Quan Hệ (ERD)

```mermaid
erDiagram
    users ||--o{ orders : "đặt hàng"
    users ||--o{ cart_items : "có giỏ hàng"
    users ||--o{ reviews : "đánh giá"
    users ||--o{ addresses : "có địa chỉ"
    
    categories ||--o{ products : "chứa"
    categories ||--o{ categories : "danh mục con"
    
    products ||--o{ product_variants : "có biến thể"
    products ||--o{ product_images : "có hình ảnh"
    products ||--o{ reviews : "được đánh giá"
    
    product_variants ||--o{ cart_items : "trong giỏ"
    product_variants ||--o{ order_items : "được đặt"
    product_variants ||--o{ inventory_logs : "ghi log kho"
    
    orders ||--o{ order_items : "chứa"
    orders ||--o| payments : "thanh toán"
    
    promotions ||--o{ promotion_products : "áp dụng cho"
    products ||--o{ promotion_products : "được khuyến mãi"
```

### Chi Tiết Từng Bảng

---

#### 1. `users` — Người dùng (Admin / Nhân viên / Khách hàng)

```sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name NVARCHAR(100) NOT NULL,
    phone VARCHAR(15),
    avatar_url VARCHAR(500),
    role ENUM('ADMIN', 'STAFF', 'CUSTOMER') NOT NULL DEFAULT 'CUSTOMER',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

| Cột | Mô tả |
|-----|--------|
| `role` | Phân quyền: ADMIN (toàn quyền), STAFF (quản lý sản phẩm/đơn hàng), CUSTOMER (mua hàng) |
| `is_active` | Soft-delete / khóa tài khoản |

---

#### 2. `addresses` — Địa chỉ giao hàng

```sql
CREATE TABLE addresses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    receiver_name NVARCHAR(100) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    province NVARCHAR(100) NOT NULL,
    district NVARCHAR(100) NOT NULL,
    ward NVARCHAR(100) NOT NULL,
    street_address NVARCHAR(255) NOT NULL,
    is_default BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 3. `categories` — Danh mục sản phẩm (hỗ trợ danh mục cha-con)

```sql
CREATE TABLE categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name NVARCHAR(100) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    description NVARCHAR(500),
    image_url VARCHAR(500),
    parent_id BIGINT DEFAULT NULL,
    sort_order INT DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

> [!TIP]
> Hỗ trợ danh mục đa cấp: Ví dụ `Áo` → `Áo thun`, `Áo sơ mi`, `Áo khoác`

---

#### 4. `products` — Sản phẩm

```sql
CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name NVARCHAR(255) NOT NULL,
    slug VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    category_id BIGINT NOT NULL,
    brand NVARCHAR(100),
    material NVARCHAR(100),
    gender ENUM('NAM', 'NU', 'UNISEX') DEFAULT 'UNISEX',
    base_price DECIMAL(12,0) NOT NULL,
    sale_price DECIMAL(12,0),
    is_featured BOOLEAN DEFAULT FALSE,
    is_active BOOLEAN DEFAULT TRUE,
    view_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (category_id) REFERENCES categories(id),
    INDEX idx_category (category_id),
    INDEX idx_gender (gender),
    INDEX idx_price (base_price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

| Cột | Mô tả |
|-----|--------|
| `base_price` | Giá gốc (VNĐ, không dùng thập phân) |
| `sale_price` | Giá khuyến mãi (NULL nếu không KM) |
| `is_featured` | Sản phẩm nổi bật hiển thị trang chủ |
| `slug` | URL-friendly name cho SEO |

---

#### 5. `product_variants` — Biến thể sản phẩm (Size + Màu)

```sql
CREATE TABLE product_variants (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    size ENUM('XS', 'S', 'M', 'L', 'XL', 'XXL', 'XXXL', 'FREE') NOT NULL,
    color NVARCHAR(50) NOT NULL,
    color_code VARCHAR(7),
    sku VARCHAR(50) NOT NULL UNIQUE,
    price_adjustment DECIMAL(12,0) DEFAULT 0,
    stock_quantity INT NOT NULL DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    UNIQUE KEY uk_variant (product_id, size, color)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

> [!IMPORTANT]
> Mỗi sản phẩm có nhiều biến thể (Size + Màu). Giá cuối = `base_price + price_adjustment`. Tồn kho được quản lý ở cấp biến thể.

---

#### 6. `product_images` — Hình ảnh sản phẩm

```sql
CREATE TABLE product_images (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    alt_text NVARCHAR(255),
    sort_order INT DEFAULT 0,
    is_primary BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 7. `orders` — Đơn hàng

```sql
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(20) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    receiver_name NVARCHAR(100) NOT NULL,
    receiver_phone VARCHAR(15) NOT NULL,
    shipping_address NVARCHAR(500) NOT NULL,
    subtotal DECIMAL(12,0) NOT NULL,
    shipping_fee DECIMAL(12,0) DEFAULT 0,
    discount_amount DECIMAL(12,0) DEFAULT 0,
    total_amount DECIMAL(12,0) NOT NULL,
    status ENUM('PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPING', 'DELIVERED', 'CANCELLED', 'RETURNED') DEFAULT 'PENDING',
    note NVARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_user (user_id),
    INDEX idx_status (status),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

**Luồng trạng thái đơn hàng:**

```mermaid
stateDiagram-v2
    [*] --> PENDING: Đặt hàng
    PENDING --> CONFIRMED: Admin xác nhận
    PENDING --> CANCELLED: Hủy đơn
    CONFIRMED --> PROCESSING: Đang xử lý
    PROCESSING --> SHIPPING: Giao hàng
    SHIPPING --> DELIVERED: Đã giao
    SHIPPING --> RETURNED: Trả hàng
    DELIVERED --> [*]
    CANCELLED --> [*]
    RETURNED --> [*]
```

---

#### 8. `order_items` — Chi tiết đơn hàng

```sql
CREATE TABLE order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    product_name NVARCHAR(255) NOT NULL,
    size VARCHAR(10) NOT NULL,
    color NVARCHAR(50) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(12,0) NOT NULL,
    total_price DECIMAL(12,0) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (variant_id) REFERENCES product_variants(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

> [!NOTE]
> `product_name`, `size`, `color`, `unit_price` được snapshot tại thời điểm đặt hàng để không bị ảnh hưởng khi sản phẩm thay đổi sau này.

---

#### 9. `cart_items` — Giỏ hàng

```sql
CREATE TABLE cart_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (variant_id) REFERENCES product_variants(id) ON DELETE CASCADE,
    UNIQUE KEY uk_cart_item (user_id, variant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 10. `payments` — Thanh toán

```sql
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE,
    method ENUM('COD', 'BANK_TRANSFER', 'MOMO', 'VNPAY') NOT NULL,
    status ENUM('PENDING', 'COMPLETED', 'FAILED', 'REFUNDED') DEFAULT 'PENDING',
    amount DECIMAL(12,0) NOT NULL,
    transaction_id VARCHAR(100),
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 11. `reviews` — Đánh giá sản phẩm

```sql
CREATE TABLE reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating TINYINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    is_approved BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id),
    UNIQUE KEY uk_review (product_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 12. `promotions` — Khuyến mãi

```sql
CREATE TABLE promotions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name NVARCHAR(255) NOT NULL,
    description NVARCHAR(500),
    discount_type ENUM('PERCENTAGE', 'FIXED_AMOUNT') NOT NULL,
    discount_value DECIMAL(12,2) NOT NULL,
    min_order_amount DECIMAL(12,0) DEFAULT 0,
    max_discount DECIMAL(12,0),
    usage_limit INT,
    used_count INT DEFAULT 0,
    start_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 13. `promotion_products` — Khuyến mãi theo sản phẩm (N-N)

```sql
CREATE TABLE promotion_products (
    promotion_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (promotion_id, product_id),
    FOREIGN KEY (promotion_id) REFERENCES promotions(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

#### 14. `inventory_logs` — Lịch sử nhập/xuất kho

```sql
CREATE TABLE inventory_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    variant_id BIGINT NOT NULL,
    type ENUM('IMPORT', 'EXPORT', 'ADJUSTMENT', 'RETURN') NOT NULL,
    quantity INT NOT NULL,
    note NVARCHAR(500),
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (variant_id) REFERENCES product_variants(id),
    FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

## 🏗️ Kiến Trúc Backend Spring Boot — Phân Tích Chi Tiết

### Cấu Trúc Thư Mục

```
backend/
├── pom.xml
├── src/main/java/com/cuahang/quanao/
│   ├── QuanAoApplication.java              ← Entry point
│   │
│   ├── config/                             ← CẤU HÌNH
│   │   ├── SecurityConfig.java
│   │   ├── CorsConfig.java
│   │   ├── SwaggerConfig.java
│   │   └── WebMvcConfig.java
│   │
│   ├── security/                           ← BẢO MẬT
│   │   ├── JwtTokenProvider.java
│   │   ├── JwtAuthenticationFilter.java
│   │   ├── CustomUserDetailsService.java
│   │   └── JwtAuthEntryPoint.java
│   │
│   ├── entity/                             ← ENTITY (JPA)
│   │   ├── User.java
│   │   ├── Address.java
│   │   ├── Category.java
│   │   ├── Product.java
│   │   ├── ProductVariant.java
│   │   ├── ProductImage.java
│   │   ├── Order.java
│   │   ├── OrderItem.java
│   │   ├── CartItem.java
│   │   ├── Payment.java
│   │   ├── Review.java
│   │   ├── Promotion.java
│   │   └── InventoryLog.java
│   │
│   ├── enums/                              ← ENUMS
│   │   ├── Role.java
│   │   ├── Gender.java
│   │   ├── Size.java
│   │   ├── OrderStatus.java
│   │   ├── PaymentMethod.java
│   │   ├── PaymentStatus.java
│   │   ├── DiscountType.java
│   │   └── InventoryType.java
│   │
│   ├── repository/                         ← REPOSITORY (DAO)
│   │   ├── UserRepository.java
│   │   ├── AddressRepository.java
│   │   ├── CategoryRepository.java
│   │   ├── ProductRepository.java
│   │   ├── ProductVariantRepository.java
│   │   ├── ProductImageRepository.java
│   │   ├── OrderRepository.java
│   │   ├── OrderItemRepository.java
│   │   ├── CartItemRepository.java
│   │   ├── PaymentRepository.java
│   │   ├── ReviewRepository.java
│   │   ├── PromotionRepository.java
│   │   └── InventoryLogRepository.java
│   │
│   ├── dto/                                ← DATA TRANSFER OBJECTS
│   │   ├── request/
│   │   │   ├── LoginRequest.java
│   │   │   ├── RegisterRequest.java
│   │   │   ├── ProductRequest.java
│   │   │   ├── OrderRequest.java
│   │   │   ├── CartItemRequest.java
│   │   │   ├── ReviewRequest.java
│   │   │   └── PromotionRequest.java
│   │   ├── response/
│   │   │   ├── ApiResponse.java
│   │   │   ├── JwtResponse.java
│   │   │   ├── ProductResponse.java
│   │   │   ├── OrderResponse.java
│   │   │   ├── CartResponse.java
│   │   │   ├── DashboardStats.java
│   │   │   ├── RevenueReport.java
│   │   │   └── PagedResponse.java
│   │   └── mapper/
│   │       ├── ProductMapper.java
│   │       ├── OrderMapper.java
│   │       └── UserMapper.java
│   │
│   ├── service/                            ← BUSINESS LOGIC
│   │   ├── AuthService.java
│   │   ├── UserService.java
│   │   ├── CategoryService.java
│   │   ├── ProductService.java
│   │   ├── OrderService.java
│   │   ├── CartService.java
│   │   ├── PaymentService.java
│   │   ├── ReviewService.java
│   │   ├── PromotionService.java
│   │   ├── InventoryService.java
│   │   ├── DashboardService.java
│   │   ├── FileStorageService.java
│   │   └── impl/
│   │       ├── AuthServiceImpl.java
│   │       ├── UserServiceImpl.java
│   │       ├── CategoryServiceImpl.java
│   │       ├── ProductServiceImpl.java
│   │       ├── OrderServiceImpl.java
│   │       ├── CartServiceImpl.java
│   │       ├── PaymentServiceImpl.java
│   │       ├── ReviewServiceImpl.java
│   │       ├── PromotionServiceImpl.java
│   │       ├── InventoryServiceImpl.java
│   │       ├── DashboardServiceImpl.java
│   │       └── FileStorageServiceImpl.java
│   │
│   ├── controller/                         ← REST CONTROLLERS
│   │   ├── AuthController.java
│   │   ├── UserController.java
│   │   ├── CategoryController.java
│   │   ├── ProductController.java
│   │   ├── OrderController.java
│   │   ├── CartController.java
│   │   ├── PaymentController.java
│   │   ├── ReviewController.java
│   │   ├── PromotionController.java
│   │   ├── InventoryController.java
│   │   ├── DashboardController.java
│   │   └── FileController.java
│   │
│   └── exception/                          ← XỬ LÝ LỖI
│       ├── GlobalExceptionHandler.java
│       ├── ResourceNotFoundException.java
│       ├── BadRequestException.java
│       ├── UnauthorizedException.java
│       └── InsufficientStockException.java
│
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   └── data.sql                            ← Seed data
│
└── src/test/java/...
```

---

### 📦 Layer 1: Entity — Chi Tiết Từng Class

> Entity là lớp ánh xạ trực tiếp với bảng trong MySQL thông qua JPA/Hibernate.

#### `User.java`
```java
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(nullable = false)
    private String password;                    // BCrypt encoded
    
    @Column(name = "full_name", nullable = false)
    private String fullName;
    
    private String phone;
    private String avatarUrl;
    
    @Enumerated(EnumType.STRING)
    private Role role;                          // ADMIN, STAFF, CUSTOMER
    
    private Boolean isActive = true;
    
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<Address> addresses;
    
    @OneToMany(mappedBy = "user")
    private List<Order> orders;
    
    // Auditing fields: createdAt, updatedAt
}
```

#### `Product.java`
```java
@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String slug;                        // SEO-friendly URL
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;
    
    private String brand;
    private String material;
    
    @Enumerated(EnumType.STRING)
    private Gender gender;                      // NAM, NU, UNISEX
    
    private BigDecimal basePrice;
    private BigDecimal salePrice;
    private Boolean isFeatured;
    private Boolean isActive;
    private Integer viewCount;
    
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<ProductVariant> variants;
    
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<ProductImage> images;
    
    @OneToMany(mappedBy = "product")
    private List<Review> reviews;
}
```

#### `ProductVariant.java`
```java
@Entity
@Table(name = "product_variants")
public class ProductVariant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;
    
    @Enumerated(EnumType.STRING)
    private Size size;                          // XS → XXXL, FREE
    
    private String color;
    private String colorCode;                   // Hex color (#FF0000)
    private String sku;                         // Mã biến thể duy nhất
    private BigDecimal priceAdjustment;         // Chênh lệch giá
    private Integer stockQuantity;              // Tồn kho
    private Boolean isActive;
}
```

#### `Order.java`
```java
@Entity
@Table(name = "orders")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "order_code", unique = true)
    private String orderCode;                   // DH-20260417-001
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
    
    private String receiverName;
    private String receiverPhone;
    private String shippingAddress;
    
    private BigDecimal subtotal;
    private BigDecimal shippingFee;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    
    @Enumerated(EnumType.STRING)
    private OrderStatus status;                 // PENDING → DELIVERED
    
    private String note;
    
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> items;
    
    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL)
    private Payment payment;
}
```

#### Các Entity còn lại

| Entity | Vai Trò | Quan Hệ Chính |
|--------|---------|----------------|
| `Address` | Địa chỉ giao hàng | `@ManyToOne → User` |
| `Category` | Danh mục (self-referencing) | `@ManyToOne → Category (parent)`, `@OneToMany → Product` |
| `ProductImage` | Hình ảnh SP | `@ManyToOne → Product` |
| `OrderItem` | Chi tiết đơn hàng | `@ManyToOne → Order`, `@ManyToOne → ProductVariant` |
| `CartItem` | Giỏ hàng | `@ManyToOne → User`, `@ManyToOne → ProductVariant` |
| `Payment` | Thanh toán | `@OneToOne → Order` |
| `Review` | Đánh giá | `@ManyToOne → Product`, `@ManyToOne → User` |
| `Promotion` | Mã khuyến mãi | `@ManyToMany → Product` |
| `InventoryLog` | Lịch sử kho | `@ManyToOne → ProductVariant`, `@ManyToOne → User (creator)` |

---

### 📦 Layer 2: Repository — Data Access

> Mỗi Repository extends `JpaRepository` với các custom query methods.

```java
// === UserRepository ===
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRole(Role role);
    Page<User> findByFullNameContaining(String name, Pageable pageable);
}

// === ProductRepository ===
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySlug(String slug);
    Page<Product> findByCategoryIdAndIsActiveTrue(Long categoryId, Pageable pageable);
    Page<Product> findByNameContainingAndIsActiveTrue(String keyword, Pageable pageable);
    List<Product> findByIsFeaturedTrueAndIsActiveTrue();
    
    @Query("SELECT p FROM Product p WHERE p.isActive = true " +
           "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
           "AND (:gender IS NULL OR p.gender = :gender) " +
           "AND (:minPrice IS NULL OR p.basePrice >= :minPrice) " +
           "AND (:maxPrice IS NULL OR p.basePrice <= :maxPrice) " +
           "AND (:keyword IS NULL OR p.name LIKE %:keyword%)")
    Page<Product> filterProducts(
        @Param("categoryId") Long categoryId,
        @Param("gender") Gender gender,
        @Param("minPrice") BigDecimal minPrice,
        @Param("maxPrice") BigDecimal maxPrice,
        @Param("keyword") String keyword,
        Pageable pageable
    );
}

// === OrderRepository ===
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    Optional<Order> findByOrderCode(String orderCode);
    
    @Query("SELECT SUM(o.totalAmount) FROM Order o " +
           "WHERE o.status = 'DELIVERED' " +
           "AND o.createdAt BETWEEN :start AND :end")
    BigDecimal calculateRevenue(@Param("start") LocalDateTime start, 
                                @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    Long countByStatus(@Param("status") OrderStatus status);
}

// === CartItemRepository ===
public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUserId(Long userId);
    Optional<CartItem> findByUserIdAndVariantId(Long userId, Long variantId);
    void deleteByUserId(Long userId);
}
```

---

### 📦 Layer 3: DTO — Data Transfer Objects

> DTO tách biệt data giữa API và Entity, tránh circular reference và chỉ trả về data cần thiết.

#### Request DTOs (nhận data từ client)

```java
// --- LoginRequest ---
public record LoginRequest(
    @NotBlank String email,
    @NotBlank String password
) {}

// --- RegisterRequest ---
public record RegisterRequest(
    @NotBlank @Email String email,
    @NotBlank @Size(min = 6) String password,
    @NotBlank String fullName,
    String phone
) {}

// --- ProductRequest ---
public record ProductRequest(
    @NotBlank String name,
    String description,
    @NotNull Long categoryId,
    String brand,
    String material,
    Gender gender,
    @NotNull BigDecimal basePrice,
    BigDecimal salePrice,
    Boolean isFeatured,
    List<VariantRequest> variants,
    List<String> imageUrls
) {}

// --- OrderRequest ---
public record OrderRequest(
    @NotNull Long addressId,
    String note,
    String promotionCode,
    PaymentMethod paymentMethod,
    List<OrderItemRequest> items        // variant_id + quantity
) {}
```

#### Response DTOs (trả data cho client)

```java
// --- ApiResponse<T> --- (Generic wrapper)
public record ApiResponse<T>(
    boolean success,
    String message,
    T data
) {}

// --- ProductResponse ---
public record ProductResponse(
    Long id, String name, String slug,
    String description, String categoryName,
    String brand, String material, String gender,
    BigDecimal basePrice, BigDecimal salePrice,
    List<VariantResponse> variants,
    List<String> images,
    Double avgRating, Integer reviewCount,
    Integer totalStock
) {}

// --- DashboardStats ---
public record DashboardStats(
    BigDecimal todayRevenue,
    BigDecimal monthRevenue,
    Long totalOrders,
    Long pendingOrders,
    Long totalProducts,
    Long totalCustomers,
    List<TopProductDTO> topProducts,
    List<RevenueByDay> revenueChart
) {}
```

#### Mapper (Entity ↔ DTO)

```java
@Component
public class ProductMapper {
    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getSlug(),
            product.getDescription(),
            product.getCategory().getName(),
            product.getBrand(),
            product.getMaterial(),
            product.getGender().name(),
            product.getBasePrice(),
            product.getSalePrice(),
            product.getVariants().stream()
                .map(this::toVariantResponse).toList(),
            product.getImages().stream()
                .map(ProductImage::getImageUrl).toList(),
            calculateAvgRating(product.getReviews()),
            product.getReviews().size(),
            calculateTotalStock(product.getVariants())
        );
    }
}
```

---

### 📦 Layer 4: Service — Business Logic

> Service chứa toàn bộ business logic, transaction management, validation.

#### `AuthService` — Xác thực

```java
public interface AuthService {
    JwtResponse login(LoginRequest request);        // Đăng nhập → JWT token
    JwtResponse register(RegisterRequest request);  // Đăng ký customer
    User getCurrentUser();                          // Lấy user từ SecurityContext
}
```
**Logic chính:**
- `login()`: Validate credentials → Tạo JWT token (access + refresh)
- `register()`: Check email unique → Encode password (BCrypt) → Save user → Tạo JWT

#### `ProductService` — Quản lý sản phẩm

```java
public interface ProductService {
    // === ADMIN/STAFF ===
    ProductResponse create(ProductRequest request);    // Tạo SP + variants + images
    ProductResponse update(Long id, ProductRequest request);
    void delete(Long id);                              // Soft-delete (isActive = false)
    void toggleFeatured(Long id);
    
    // === PUBLIC ===
    ProductResponse getBySlug(String slug);
    PagedResponse<ProductResponse> filter(ProductFilterParams params);
    List<ProductResponse> getFeatured();
    List<ProductResponse> getRelated(Long productId);  // Cùng category
}
```
**Logic chính:**
- `create()`: Generate slug → Validate category → Save product → Bulk save variants → Save images
- `filter()`: Dynamic query với nhiều điều kiện (category, price range, gender, keyword, sort)
- `getRelated()`: Lấy sản phẩm cùng category, exclude sản phẩm hiện tại

#### `OrderService` — Quản lý đơn hàng

```java
public interface OrderService {
    // === CUSTOMER ===
    OrderResponse placeOrder(OrderRequest request);    // Đặt hàng
    OrderResponse cancelOrder(Long orderId);           // Hủy đơn (nếu PENDING)
    List<OrderResponse> getMyOrders();                 // Lịch sử đơn hàng
    
    // === ADMIN/STAFF ===
    PagedResponse<OrderResponse> getAllOrders(OrderFilterParams params);
    OrderResponse updateStatus(Long orderId, OrderStatus newStatus);
}
```
**Logic chính của `placeOrder()`:**
1. Validate từng item: kiểm tra variant tồn tại, kiểm tra tồn kho đủ
2. Apply promotion code (nếu có): validate code, tính discount
3. Tính `subtotal`, `shippingFee`, `discountAmount`, `totalAmount`
4. Trừ tồn kho (`stock_quantity -= quantity`)
5. Tạo `Order` + `OrderItem` + `Payment` record
6. Xóa giỏ hàng các items đã mua
7. Ghi `InventoryLog` (EXPORT)

> [!CAUTION]
> `placeOrder()` PHẢI dùng `@Transactional` để đảm bảo tính nguyên tử. Nếu bất kỳ bước nào fail → rollback toàn bộ.

#### `CartService` — Giỏ hàng

```java
public interface CartService {
    CartResponse getCart();                             // Lấy giỏ hàng
    CartResponse addToCart(CartItemRequest request);    // Thêm/cập nhật item
    CartResponse updateQuantity(Long itemId, int qty);
    void removeItem(Long itemId);
    void clearCart();
}
```

#### `DashboardService` — Thống kê (Admin)

```java
public interface DashboardService {
    DashboardStats getStats();                          // Tổng quan
    List<RevenueByDay> getRevenueChart(LocalDate from, LocalDate to);
    List<TopProductDTO> getTopProducts(int limit);     // SP bán chạy
    List<OrderStatusCount> getOrderStatusDistribution();
}
```

#### `InventoryService` — Quản lý kho

```java
public interface InventoryService {
    void importStock(Long variantId, int quantity, String note);    // Nhập kho
    void adjustStock(Long variantId, int quantity, String note);    // Điều chỉnh
    PagedResponse<InventoryLog> getLogs(Long variantId, Pageable pageable);
    List<ProductVariant> getLowStockVariants(int threshold);        // Sắp hết hàng
}
```

#### Các Service còn lại

| Service | Chức năng chính |
|---------|----------------|
| `UserService` | CRUD users, cập nhật profile, đổi mật khẩu, quản lý địa chỉ |
| `CategoryService` | CRUD categories, lấy cây danh mục (tree structure) |
| `PaymentService` | Xử lý thanh toán, cập nhật trạng thái payment |
| `ReviewService` | Tạo/duyệt review, tính rating trung bình |
| `PromotionService` | CRUD promotions, validate mã KM, apply discount |
| `FileStorageService` | Upload/delete ảnh sản phẩm (lưu local hoặc cloud) |

---

### 📦 Layer 5: Controller — REST API Endpoints

#### Tổng quan API Design

| Prefix | Controller | Mô tả | Auth |
|--------|-----------|--------|------|
| `/api/auth` | AuthController | Đăng nhập, đăng ký | Public |
| `/api/products` | ProductController | CRUD sản phẩm | Public (GET), STAFF+ (CUD) |
| `/api/categories` | CategoryController | CRUD danh mục | Public (GET), ADMIN (CUD) |
| `/api/orders` | OrderController | Đặt hàng, quản lý ĐH | CUSTOMER+, STAFF+ |
| `/api/cart` | CartController | Giỏ hàng | CUSTOMER |
| `/api/users` | UserController | Quản lý users | ADMIN |
| `/api/reviews` | ReviewController | Đánh giá SP | CUSTOMER (POST), Public (GET) |
| `/api/promotions` | PromotionController | Mã khuyến mãi | ADMIN |
| `/api/inventory` | InventoryController | Quản lý kho | STAFF+ |
| `/api/dashboard` | DashboardController | Thống kê | ADMIN |
| `/api/files` | FileController | Upload ảnh | STAFF+ |

#### Chi tiết API cho từng Controller

```
==========================================================
AuthController (/api/auth)
==========================================================
POST   /login                  → JwtResponse
POST   /register               → JwtResponse
POST   /refresh-token           → JwtResponse
GET    /me                      → UserResponse

==========================================================
ProductController (/api/products)
==========================================================
GET    /                        → PagedResponse<ProductResponse>    (filter, sort, paging)
GET    /{slug}                  → ProductResponse
GET    /featured                → List<ProductResponse>
GET    /{id}/related            → List<ProductResponse>
POST   /                        → ProductResponse                   [STAFF+]
PUT    /{id}                    → ProductResponse                   [STAFF+]
DELETE /{id}                    → void                              [STAFF+]
PATCH  /{id}/toggle-featured    → void                              [ADMIN]

==========================================================
OrderController (/api/orders)
==========================================================
POST   /                        → OrderResponse                    [CUSTOMER]
GET    /my-orders               → List<OrderResponse>              [CUSTOMER]
GET    /                        → PagedResponse<OrderResponse>     [STAFF+]
GET    /{id}                    → OrderResponse
PATCH  /{id}/status             → OrderResponse                    [STAFF+]
PATCH  /{id}/cancel             → OrderResponse                    [CUSTOMER]

==========================================================
CartController (/api/cart)
==========================================================
GET    /                        → CartResponse                     [CUSTOMER]
POST   /items                   → CartResponse                     [CUSTOMER]
PUT    /items/{id}              → CartResponse                     [CUSTOMER]
DELETE /items/{id}              → void                             [CUSTOMER]
DELETE /clear                   → void                             [CUSTOMER]

==========================================================
DashboardController (/api/dashboard)
==========================================================
GET    /stats                   → DashboardStats                   [ADMIN]
GET    /revenue-chart           → List<RevenueByDay>               [ADMIN]
GET    /top-products            → List<TopProductDTO>              [ADMIN]
```

---

### 📦 Layer 6: Security (JWT + Spring Security)

```mermaid
sequenceDiagram
    participant Client
    participant Filter as JwtAuthFilter
    participant Controller
    participant Service
    participant DB

    Client->>Filter: Request + Bearer Token
    Filter->>Filter: Extract & Validate JWT
    Filter->>Controller: Authenticated Request
    Controller->>Service: Business Logic
    Service->>DB: Data Access
    DB-->>Client: Response
```

**Phân quyền chi tiết:**

| Role | Quyền |
|------|-------|
| `ADMIN` | Toàn quyền: CRUD users, sản phẩm, đơn hàng, KM, thống kê, kho |
| `STAFF` | Quản lý sản phẩm, đơn hàng, kho hàng. Không quản lý users/promotions |
| `CUSTOMER` | Xem SP, giỏ hàng, đặt hàng, đánh giá, quản lý profile |

---

## 🎨 Frontend React — Cấu Trúc

### Cấu trúc thư mục

```
frontend/
├── index.html
├── package.json
├── vite.config.js
├── src/
│   ├── main.jsx
│   ├── App.jsx
│   ├── api/                        ← Axios config + API calls
│   │   ├── axiosClient.js
│   │   ├── authApi.js
│   │   ├── productApi.js
│   │   ├── orderApi.js
│   │   ├── cartApi.js
│   │   └── dashboardApi.js
│   ├── components/                 ← Shared components
│   │   ├── Layout/
│   │   ├── Navbar/
│   │   ├── Footer/
│   │   ├── ProductCard/
│   │   ├── CartDrawer/
│   │   └── ...
│   ├── pages/                      ← Route pages
│   │   ├── Home/
│   │   ├── Shop/
│   │   ├── ProductDetail/
│   │   ├── Cart/
│   │   ├── Checkout/
│   │   ├── OrderHistory/
│   │   ├── Login/
│   │   ├── Register/
│   │   └── admin/
│   │       ├── Dashboard/
│   │       ├── Products/
│   │       ├── Orders/
│   │       ├── Users/
│   │       ├── Promotions/
│   │       └── Inventory/
│   ├── context/                    ← React Context (Auth, Cart)
│   │   ├── AuthContext.jsx
│   │   └── CartContext.jsx
│   ├── hooks/                      ← Custom hooks
│   ├── utils/                      ← Helpers (format VND, etc.)
│   └── styles/                     ← Global CSS
│       └── index.css
```

### Các trang chính

| Trang | Route | Mô tả |
|-------|-------|--------|
| **Trang chủ** | `/` | Banner, SP nổi bật, danh mục |
| **Cửa hàng** | `/shop` | Lọc + Tìm kiếm SP, phân trang |
| **Chi tiết SP** | `/product/:slug` | Ảnh, mô tả, chọn size/màu, đánh giá |
| **Giỏ hàng** | `/cart` | Danh sách items, cập nhật SL |
| **Thanh toán** | `/checkout` | Chọn địa chỉ, mã KM, phương thức TT |
| **Lịch sử ĐH** | `/orders` | Danh sách đơn hàng của customer |
| **Admin Dashboard** | `/admin` | Thống kê tổng quan, biểu đồ |
| **Admin Sản phẩm** | `/admin/products` | CRUD sản phẩm + variants |
| **Admin Đơn hàng** | `/admin/orders` | Quản lý, cập nhật trạng thái ĐH |

---

## 🚀 Kế Hoạch Triển Khai (Phân Phase)

### Phase 1: Foundation (Nền tảng) — 3-4 ngày
- [x] Setup Spring Boot project + MySQL connection
- [ ] Tạo toàn bộ database schema (migration script)
- [ ] Implement Entity layer + Enum layer
- [ ] Implement Repository layer
- [ ] Setup Spring Security + JWT authentication
- [ ] Implement AuthController (login/register)
- [ ] Setup React + Vite project
- [ ] Implement Login/Register pages

### Phase 2: Core Features (Lõi) — 5-7 ngày
- [ ] CRUD Categories (Backend + Frontend Admin)
- [ ] CRUD Products + Variants + Images (Backend + Frontend Admin)
- [ ] Shop page với filter/search/pagination
- [ ] Product Detail page (chọn size, màu)
- [ ] Cart (thêm/xóa/cập nhật giỏ hàng)
- [ ] Checkout flow + Order creation

### Phase 3: Management (Quản lý) — 3-4 ngày
- [ ] Admin Dashboard (thống kê doanh thu, biểu đồ)
- [ ] Order Management (cập nhật trạng thái)
- [ ] Inventory Management (nhập kho, cảnh báo hết hàng)
- [ ] User Management (Admin)

### Phase 4: Enhancement (Nâng cao) — 2-3 ngày
- [ ] Review & Rating system
- [ ] Promotion/Coupon system
- [ ] Image upload (sản phẩm)
- [ ] Responsive design
- [ ] UI polish & animations

---

## ✅ Verification Plan

### Automated Tests
- Unit tests cho Service layer (JUnit 5 + Mockito)
- Integration tests cho Repository layer (H2 in-memory)
- API tests cho Controller layer (MockMvc)
- `mvn test` để chạy toàn bộ test suite

### Manual Verification
- Test full flow: Register → Login → Browse → Add to Cart → Checkout → Admin xác nhận ĐH
- Test phân quyền: Customer không access được Admin pages
- Test edge cases: hết hàng, mã KM hết hạn, trùng email

### Browser Testing
- Verify responsive trên mobile/tablet/desktop
- Test cross-browser (Chrome, Firefox, Edge)

---

## Open Questions

> [!IMPORTANT]
> **1. Phương thức thanh toán:** Bạn muốn tích hợp cổng thanh toán thật (VNPay, MoMo) hay chỉ cần COD + Bank Transfer (mock)?

> [!IMPORTANT]
> **2. Upload ảnh:** Lưu ảnh ở local server hay tích hợp cloud storage (Cloudinary, AWS S3)?

> [!IMPORTANT]
> **3. Ngôn ngữ giao diện:** Giao diện hiển thị tiếng Việt hay tiếng Anh?

> [!NOTE]
> **4. Seed data:** Bạn có muốn tạo sẵn dữ liệu mẫu (sản phẩm, danh mục) hay bắt đầu trống?
