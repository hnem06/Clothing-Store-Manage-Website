# 🏬 Hệ Thống Quản Lý & Bán Quần Áo Online

> **Mục tiêu**: Xây dựng web application quản lý cửa hàng quần áo với đầy đủ chức năng: quản lý sản phẩm, đơn hàng, khách hàng, kho hàng, khuyến mãi, thống kê doanh thu, và giao diện mua sắm cho khách hàng.

---

## 📋 Tổng Quan Công Nghệ

| Layer | Technology | Version |
|-------|-----------|---------|
| **Backend** | Java + Spring Boot | Java 17, Spring Boot 3.2.5 |
| **Frontend** | React + Vite | Vite 8.x |
| **Database** | H2 (file-based, embedded) | — |
| **ORM** | Spring Data JPA (Hibernate) | — |
| **Authentication** | Spring Security + JWT (jjwt 0.12.5) | — |
| **Build Tool** | Maven | — |
| **UI Library** | Ant Design (antd) | 6.x |
| **Chart** | Recharts | 3.x |
| **HTTP Client** | Axios | 1.x |
| **Routing** | React Router DOM | 7.x |

---

## 🚀 Hướng Dẫn Cài Đặt & Chạy

### Yêu Cầu

- **Java 17** trở lên
- **Node.js 18+** & npm
- **Maven 3.9+** (hoặc dùng Maven wrapper có sẵn trong project)

### 1. Clone project

```bash
git clone https://github.com/hnem06/Clothing-Store-Manage-Website.git
cd Clothing-Store-Manage-Website
```

### 2. Chạy Backend

```bash
cd backend
mvn spring-boot:run
```

> Backend sẽ chạy tại `http://localhost:8080`
> H2 Console: `http://localhost:8080/h2-console` (username: `sa`, password: trống)

### 3. Chạy Frontend

```bash
cd frontend
npm install
npm run dev
```

> Frontend sẽ chạy tại `http://localhost:5173`

### Tài khoản mặc định (Seed Data)

| Role | Email | Password |
|------|-------|----------|
| **Admin** | `admin@cuahang.com` | `admin123` |
| **Staff** | `staff@cuahang.com` | `staff123` |
| **Customer** | `customer@gmail.com` | `customer123` |

---

## 🗄️ Cơ Sở Dữ Liệu — Sơ Đồ Quan Hệ

> Project sử dụng **H2 Database** (embedded, file-based) — không cần cài đặt DB server. File dữ liệu lưu tại `backend/quanao.mv.db`, Hibernate tự tạo schema qua `ddl-auto: update`.

### ERD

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

### Danh sách Entity

| Entity | Bảng | Mô tả |
|--------|------|--------|
| `User` | `users` | Người dùng (Admin / Staff / Customer) |
| `Address` | `addresses` | Địa chỉ giao hàng (tỉnh/quận/phường) |
| `Category` | `categories` | Danh mục sản phẩm (hỗ trợ cha-con) |
| `Product` | `products` | Sản phẩm (tên, giá, thương hiệu, giới tính...) |
| `ProductVariant` | `product_variants` | Biến thể (Size + Màu + Tồn kho) |
| `ProductImage` | `product_images` | Hình ảnh sản phẩm |
| `Order` | `orders` | Đơn hàng |
| `OrderItem` | `order_items` | Chi tiết đơn hàng (snapshot giá tại thời điểm đặt) |
| `CartItem` | `cart_items` | Giỏ hàng |
| `Payment` | `payments` | Thanh toán (COD, Bank Transfer) |
| `Review` | `reviews` | Đánh giá sản phẩm (1–5 sao) |
| `Promotion` | `promotions` | Mã khuyến mãi |
| `InventoryLog` | `inventory_logs` | Lịch sử nhập/xuất kho |

### Luồng trạng thái đơn hàng

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: Đặt hàng (Bank Transfer)
    [*] --> PENDING: Đặt hàng (COD)
    PENDING_PAYMENT --> PENDING: Thanh toán thành công (Webhook)
    PENDING_PAYMENT --> CANCELLED: Hết thời gian thanh toán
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

## 🏗️ Kiến Trúc Backend (Spring Boot)

### Cấu Trúc Thư Mục

```
backend/
├── pom.xml
├── src/main/java/com/cuahang/quanao/
│   ├── QuanAoApplication.java              ← Entry point
│   │
│   ├── config/                             ← CẤU HÌNH
│   │   ├── SecurityConfig.java             ← Spring Security filter chain
│   │   ├── CorsConfig.java                 ← CORS cho frontend
│   │   ├── DataInitializer.java            ← Seed data (admin account, demo data)
│   │   ├── Web2mProperties.java            ← Cấu hình webhook thanh toán
│   │   └── WebMvcConfig.java               ← Static resource mapping
│   │
│   ├── security/                           ← BẢO MẬT JWT
│   │   ├── JwtTokenProvider.java           ← Tạo & validate JWT token
│   │   ├── JwtAuthenticationFilter.java    ← Filter xác thực request
│   │   └── CustomUserDetailsService.java   ← Load user từ DB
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
│   ├── enums/
│   │   ├── Role.java                       ← ADMIN, STAFF, CUSTOMER
│   │   ├── Gender.java                     ← NAM, NU, UNISEX
│   │   ├── ProductSize.java                ← XS → XXXL, FREE
│   │   ├── OrderStatus.java                ← PENDING_PAYMENT, PENDING, CONFIRMED...
│   │   ├── PaymentMethod.java              ← COD, BANK_TRANSFER, MOMO, VNPAY
│   │   ├── PaymentStatus.java              ← PENDING, COMPLETED, FAILED, REFUNDED
│   │   ├── DiscountType.java               ← PERCENTAGE, FIXED_AMOUNT
│   │   └── InventoryType.java              ← IMPORT, EXPORT, ADJUSTMENT, RETURN
│   │
│   ├── repository/                         ← REPOSITORY (Spring Data JPA)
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
│   ├── dto/
│   │   ├── request/
│   │   │   ├── LoginRequest.java
│   │   │   ├── RegisterRequest.java
│   │   │   ├── ProductRequest.java
│   │   │   ├── OrderRequest.java
│   │   │   └── CartItemRequest.java
│   │   └── response/
│   │       ├── ApiResponse.java            ← Generic response wrapper
│   │       ├── JwtResponse.java
│   │       ├── ProductResponse.java
│   │       ├── OrderResponse.java
│   │       ├── CartResponse.java
│   │       ├── CategoryResponse.java
│   │       ├── UserResponse.java
│   │       ├── DashboardStats.java
│   │       └── PagedResponse.java
│   │
│   ├── service/
│   │   └── impl/
│   │       ├── AuthServiceImpl.java        ← Đăng nhập, đăng ký, JWT
│   │       ├── ProductServiceImpl.java     ← CRUD sản phẩm + variants
│   │       ├── OrderServiceImpl.java       ← Đặt hàng, quản lý đơn hàng
│   │       ├── CartServiceImpl.java        ← Giỏ hàng
│   │       ├── CategoryServiceImpl.java    ← Quản lý danh mục
│   │       ├── DashboardServiceImpl.java   ← Thống kê doanh thu
│   │       └── WebhookService.java         ← Xử lý webhook thanh toán Web2M
│   │
│   ├── controller/                         ← REST CONTROLLERS
│   │   ├── AuthController.java
│   │   ├── ProductController.java
│   │   ├── OrderController.java
│   │   ├── CartController.java
│   │   ├── CategoryController.java
│   │   ├── UserController.java
│   │   ├── AddressController.java
│   │   ├── DashboardController.java
│   │   └── WebhookController.java          ← Webhook nhận thông báo thanh toán
│   │
│   └── exception/                          ← XỬ LÝ LỖI
│       ├── GlobalExceptionHandler.java
│       ├── ResourceNotFoundException.java
│       ├── BadRequestException.java
│       └── InsufficientStockException.java
│
└── src/main/resources/
    └── application.yml
```

---

### REST API Endpoints

| Prefix | Controller | Mô tả | Auth |
|--------|-----------|--------|------|
| `/api/auth` | AuthController | Đăng nhập, đăng ký | Public |
| `/api/products` | ProductController | CRUD sản phẩm | Public (GET), STAFF+ (CUD) |
| `/api/categories` | CategoryController | CRUD danh mục | Public (GET), ADMIN (CUD) |
| `/api/orders` | OrderController | Đặt hàng, quản lý ĐH | CUSTOMER+, STAFF+ |
| `/api/cart` | CartController | Giỏ hàng | CUSTOMER |
| `/api/users` | UserController | Quản lý users | ADMIN |
| `/api/addresses` | AddressController | Quản lý địa chỉ giao hàng | CUSTOMER |
| `/api/dashboard` | DashboardController | Thống kê | ADMIN |
| `/api/webhook` | WebhookController | Webhook thanh toán (Web2M) | Public (IP-verified) |

### Phân quyền (Roles)

| Role | Quyền |
|------|-------|
| `ADMIN` | Toàn quyền: CRUD users, sản phẩm, đơn hàng, KM, thống kê, kho |
| `STAFF` | Quản lý sản phẩm, đơn hàng, kho hàng |
| `CUSTOMER` | Xem SP, giỏ hàng, đặt hàng, đánh giá, quản lý profile & địa chỉ |

### Luồng xác thực JWT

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

---

## 🎨 Frontend React — Cấu Trúc

### Cấu trúc thư mục

```
frontend/
├── index.html
├── package.json
├── vite.config.js
├── src/
│   ├── main.jsx                    ← Entry point
│   ├── App.jsx                     ← Router setup
│   │
│   ├── api/                        ← Axios config + API calls
│   │   ├── axiosClient.js          ← Base Axios instance + interceptors
│   │   ├── authApi.js
│   │   ├── productApi.js
│   │   ├── orderApi.js
│   │   ├── cartApi.js
│   │   ├── categoryApi.js
│   │   ├── addressApi.js
│   │   ├── userApi.js
│   │   └── dashboardApi.js
│   │
│   ├── components/
│   │   └── Layout/                 ← Layout chung (Navbar, Sidebar, Footer)
│   │
│   ├── pages/
│   │   ├── Home/                   ← Trang chủ
│   │   ├── Shop/                   ← Cửa hàng (lọc, tìm kiếm, phân trang)
│   │   ├── ProductDetail/          ← Chi tiết sản phẩm
│   │   ├── Cart/                   ← Giỏ hàng
│   │   ├── Checkout/               ← Thanh toán
│   │   ├── Payment/                ← Trang thanh toán (QR chuyển khoản)
│   │   ├── OrderHistory/           ← Lịch sử đơn hàng
│   │   ├── Login/                  ← Đăng nhập
│   │   ├── Register/               ← Đăng ký
│   │   └── admin/                  ← Admin Panel
│   │       ├── Dashboard/          ← Thống kê tổng quan, biểu đồ
│   │       ├── Products/           ← CRUD sản phẩm
│   │       ├── Orders/             ← Quản lý đơn hàng
│   │       ├── Categories/         ← Quản lý danh mục
│   │       └── Users/              ← Quản lý users
│   │
│   ├── context/
│   │   └── AuthContext.jsx         ← Auth state management
│   │
│   ├── utils/
│   │   └── helpers.js              ← Format VNĐ, date, etc.
│   │
│   └── styles/
│       └── index.css               ← Global CSS
```

### Các trang chính

| Trang | Route | Mô tả |
|-------|-------|--------|
| **Trang chủ** | `/` | Banner, SP nổi bật, danh mục |
| **Cửa hàng** | `/shop` | Lọc + Tìm kiếm SP, phân trang |
| **Chi tiết SP** | `/product/:slug` | Ảnh, mô tả, chọn size/màu, đánh giá |
| **Giỏ hàng** | `/cart` | Danh sách items, cập nhật SL |
| **Thanh toán** | `/checkout` | Chọn địa chỉ, mã KM, phương thức TT |
| **Thanh toán QR** | `/payment/:orderId` | QR chuyển khoản ngân hàng |
| **Lịch sử ĐH** | `/orders` | Danh sách đơn hàng của customer |
| **Đăng nhập** | `/login` | Đăng nhập |
| **Đăng ký** | `/register` | Đăng ký tài khoản |
| **Admin Dashboard** | `/admin` | Thống kê tổng quan, biểu đồ |
| **Admin Sản phẩm** | `/admin/products` | CRUD sản phẩm + variants |
| **Admin Đơn hàng** | `/admin/orders` | Quản lý, cập nhật trạng thái ĐH |
| **Admin Danh mục** | `/admin/categories` | CRUD danh mục |
| **Admin Users** | `/admin/users` | Quản lý người dùng |

---

## 💳 Tích Hợp Thanh Toán — Web2M Webhook

Hệ thống hỗ trợ **2 phương thức thanh toán**:
- **COD** (Thanh toán khi nhận hàng) — đơn hàng tạo với trạng thái `PENDING`
- **Chuyển khoản ngân hàng** — đơn hàng tạo với trạng thái `PENDING_PAYMENT`, tự động xác nhận qua webhook

### Luồng thanh toán chuyển khoản

```mermaid
sequenceDiagram
    participant U as Khách hàng
    participant FE as Frontend
    participant BE as Backend
    participant W2M as Web2M

    U->>FE: Chọn "Chuyển khoản" & Đặt hàng
    FE->>BE: POST /api/orders (paymentMethod=BANK_TRANSFER)
    BE->>FE: Order (status=PENDING_PAYMENT, bankInfo, QR)
    FE->>U: Hiển thị thông tin chuyển khoản + QR VietQR
    Note over U: Khách chuyển khoản qua app ngân hàng
    W2M->>BE: POST /api/webhook/web2m (Bearer Token)
    BE->>BE: Xác thực token, match orderCode trong nội dung CK
    BE->>BE: Cập nhật Payment → COMPLETED, Order → PENDING
    FE->>BE: Polling GET /api/orders/{id} mỗi 5s
    BE->>FE: Order với payment.status=COMPLETED
    FE->>U: Hiển thị "Thanh toán thành công!"
```

### Chi tiết xử lý

1. **Tạo đơn**: Khi khách chọn `BANK_TRANSFER`, đơn hàng được tạo với `status = PENDING_PAYMENT` và `payment.status = PENDING`
2. **Hiển thị QR**: Frontend hiển thị mã QR VietQR với số tiền và nội dung chuyển khoản là mã đơn hàng (VD: `DH-20260423-001`)
3. **Webhook xác nhận**: Khi tiền về tài khoản, Web2M gửi POST request tới `/api/webhook/web2m`. Backend xác thực Bearer Token, parse nội dung giao dịch để tìm mã đơn hàng, kiểm tra số tiền khớp → cập nhật trạng thái
4. **Polling**: Frontend polling trạng thái đơn hàng mỗi 5 giây. Khi phát hiện thanh toán thành công → hiển thị thông báo
5. **Đổi phương thức**: Khách có thể đổi từ chuyển khoản sang COD khi đơn đang ở trạng thái `PENDING_PAYMENT`

---

## 📁 Cấu Trúc Project Tổng Quan

```
Clothing-Store-Manage-Website/
├── backend/                ← Spring Boot REST API
├── frontend/               ← React + Vite SPA
├── .gitignore
└── README.md
```

---

## 📄 License

This project is for educational purposes.
