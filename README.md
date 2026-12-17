# Hệ Thống Quản Lý & Bán Quần Áo Online

> **Bài Tập Lớn**: Xây dựng web application quản lý cửa hàng quần áo trực tuyến với đầy đủ chức năng — quản lý sản phẩm, đơn hàng, khách hàng, kho hàng, khuyến mãi, thống kê doanh thu và giao diện mua sắm cho khách hàng.

---

## Mục Lục

- [Tổng Quan Công Nghệ](#tổng-quan-công-nghệ)
- [Hướng Dẫn Cài Đặt & Chạy](#hướng-dẫn-cài-đặt--chạy)
- [Cơ Sở Dữ Liệu](#cơ-sở-dữ-liệu)
- [Kiến Trúc Backend](#kiến-trúc-backend-spring-boot)
- [API Documentation (Swagger UI)](#api-documentation-swagger-ui)
- [Frontend React](#frontend-react)
- [Tích Hợp Thanh Toán](#tích-hợp-thanh-toán--webhook-ngân-hàng)
- [Kiểm Thử](#kiểm-thử)
- [Cấu Trúc Project](#cấu-trúc-project-tổng-quan)

---

## Tổng Quan Công Nghệ

| Layer | Technology | Version |
|-------|-----------|---------|
| **Backend** | Java + Spring Boot | Java 17, Spring Boot 3.2.5 |
| **Frontend** | React + Vite | React 18, Vite 5.x |
| **Database** | MySQL (XAMPP) | 8.x |
| **ORM** | Spring Data JPA (Hibernate) | 6.4 |
| **Authentication** | Spring Security + JWT (jjwt) | 0.12.5 |
| **Build Tool** | Maven (Maven Wrapper) | 3.9+ |
| **UI Library** | Ant Design (antd) | 5.x |
| **Chart** | Recharts | 2.x |
| **HTTP Client** | Axios | 1.x |
| **Routing** | React Router DOM | 7.x |
| **Payment** | VietQR + webhook báo giao dịch ngân hàng | — |

---

## Hướng Dẫn Cài Đặt & Chạy

### Yêu Cầu Hệ Thống

| Phần mềm | Phiên bản | Tải về |
|-----------|-----------|--------|
| **Java JDK** | 17 trở lên | [Oracle JDK](https://www.oracle.com/java/technologies/downloads/) hoặc [OpenJDK](https://adoptium.net/) |
| **Node.js** | 18 trở lên | [nodejs.org](https://nodejs.org/) |
| **XAMPP** | Mới nhất | [apachefriends.org](https://www.apachefriends.org/) |
| **Git** | Mới nhất | [git-scm.com](https://git-scm.com/) |

> Maven **không cần cài riêng** — project đã có sẵn Maven Wrapper (`mvnw`).

---

### Bước 1 — Clone project

```bash
git clone https://github.com/hnem06/Clothing-Store-Manage-Website.git
cd Clothing-Store-Manage-Website
```

---

### Bước 2 — Tạo Database MySQL

1. Mở **XAMPP Control Panel** → Start **MySQL** và **Apache**
2. Truy cập **PHPMyAdmin** tại `http://localhost/phpmyadmin`
3. Tạo database mới tên `store` (charset: `utf8mb4_general_ci`)
4. (Nên làm) Chọn database `store` → **Import** → chọn file [`database/store.sql`](database/store.sql) → **Go**.
   File gồm 16 bảng và dữ liệu mẫu: 3 tài khoản, danh mục, 25 sản phẩm có biến thể size – màu và ảnh
   (ảnh nằm sẵn trong `backend/uploads/`), mã khuyến mãi, vài đơn hàng thử.
   Dòng lệnh: `mysql -u root store < database/store.sql`

> Bỏ qua bước 4 thì Hibernate vẫn tự tạo toàn bộ bảng khi backend khởi động lần đầu (`ddl-auto: update`) và chỉ tạo 3 tài khoản mặc định, chưa có sản phẩm.

---

### Bước 3 — Cấu hình Backend

File cấu hình chính: `backend/src/main/resources/application.yml`

**Cấu hình mặc định** (chạy luôn không cần chỉnh):

| Cấu hình | Giá trị mặc định | Ghi chú |
|-----------|-------------------|---------|
| MySQL URL | `localhost:3306/store` | Database `store` |
| MySQL user | `root` (không mật khẩu) | Mặc định XAMPP |
| Server port | `8088` | Backend API |
| Upload dir | `./uploads` | Lưu ảnh sản phẩm |
| JWT expiry | 24 giờ | Token hết hạn |

**Nếu cần tuỳ chỉnh**, tạo file `.env` trong thư mục `backend/`:

```bash
cp backend/.env.example backend/.env
```

Rồi sửa các giá trị trong `backend/.env`:

```env
# JWT Secret (đổi khi deploy production)
JWT_SECRET=your-secret-key-here
JWT_EXPIRATION=86400000

# Thư mục lưu ảnh upload
UPLOAD_DIR=./uploads

# CORS - danh sách URL frontend được phép truy cập
CORS_ORIGINS=http://localhost:5173,http://localhost:3000

# Thanh toán chuyển khoản (xem Bước 5)
BANK_NAME=ACB
BANK_BIN=970416
BANK_ACCOUNT_NUMBER=
BANK_ACCOUNT_NAME=
BANK_WEBHOOK_SIGNATURE=
BANK_WEBHOOK_TOKEN=
```

---

### Bước 4 — Cấu hình Frontend

File cấu hình: `frontend/.env`

```bash
cp frontend/.env.example frontend/.env
```

Nội dung mặc định (chạy local không cần chỉnh):

```env
# URL API backend (có /api)
VITE_API_URL=http://localhost:8088/api

# URL backend (không có /api — dùng để hiển thị ảnh)
VITE_BACKEND_URL=http://localhost:8088
```

---

### Bước 5 — Cấu hình Thanh Toán Chuyển Khoản (Tuỳ chọn)

> Bỏ qua bước này nếu chỉ dùng thanh toán COD.

Để kích hoạt thanh toán **chuyển khoản ngân hàng tự động**:

1. Đăng ký một dịch vụ báo giao dịch ngân hàng (dịch vụ theo dõi tài khoản và gọi webhook khi có tiền vào), thêm tài khoản nhận tiền.
2. Lấy **chữ ký API** (dịch vụ gửi trong header `signature`) hoặc **token** (gửi trong header `Authorization: Bearer …`).
3. Cấu hình webhook URL: `https://your-domain/api/webhook/bank`
4. Điền thông tin vào `backend/.env`:

```env
BANK_NAME=MB
BANK_BIN=970422
BANK_ACCOUNT_NUMBER=1234567890
BANK_ACCOUNT_NAME=NGUYEN VAN A
BANK_WEBHOOK_SIGNATURE=chu-ky-lay-tu-dich-vu
BANK_WEBHOOK_TOKEN=
```

| Biến | Mô tả |
|------|-------|
| `BANK_NAME` | Tên ngân hàng (VD: `ACB`, `VCB`, `MB`) |
| `BANK_BIN` | Mã BIN ngân hàng ([tra cứu tại đây](https://www.vietqr.io/danh-sach-ngan-hang)) |
| `BANK_ACCOUNT_NUMBER` | Số tài khoản nhận tiền (in trên mã QR, phải trùng tài khoản dịch vụ đang theo dõi) |
| `BANK_ACCOUNT_NAME` | Tên chủ tài khoản (viết hoa, không dấu) |
| `BANK_WEBHOOK_SIGNATURE` | Chữ ký API, so với header `signature` |
| `BANK_WEBHOOK_TOKEN` | Token, so với header `Authorization: Bearer …` (dùng khi dịch vụ xác thực kiểu Bearer) |

Điền ít nhất một trong hai biến xác thực; để trống cả hai thì webhook từ chối mọi request (401).

---

### Bước 6 — Chạy Project

#### macOS

```bash
# Terminal 1 — Backend
cd backend
chmod +x mvnw
./mvnw spring-boot:run

# Terminal 2 — Frontend
cd frontend
npm install
npm run dev
```

Hoặc nhấp đúp file `run.command`:
- `backend/run.command` → chạy Backend
- `frontend/run.command` → chạy Frontend

#### Windows

```bash
# Terminal 1 — Backend
cd backend
mvnw.cmd spring-boot:run

# Terminal 2 — Frontend
cd frontend
npm install
npm run dev
```

#### Truy cập

| Dịch vụ | URL |
|---------|-----|
| Frontend (giao diện) | `http://localhost:5173` |
| Backend API | `http://localhost:8088` |
| PHPMyAdmin | `http://localhost/phpmyadmin` |

---

### Tài Khoản Mặc Định

Hệ thống tự tạo tài khoản seed khi database trống:

| Vai trò | Email | Mật khẩu |
|---------|-------|-----------|
| **Admin** | `admin@cuahang.com` | `admin123` |
| **Staff** | `staff@cuahang.com` | `staff123` |
| **Customer** | `customer@gmail.com` | `customer123` |

> Đăng nhập Admin: vào `http://localhost:5173/login` → dùng tài khoản Admin → tự động vào trang quản trị.

---

### Xử Lý Lỗi Thường Gặp

| Lỗi | Nguyên nhân | Cách sửa |
|-----|-------------|----------|
| `Connection refused: localhost:3306` | MySQL chưa chạy | Mở XAMPP → Start MySQL |
| `Unknown database 'store'` | Chưa tạo database | Vào PHPMyAdmin → tạo database `store` |
| `EACCES: permission denied` (macOS) | mvnw chưa có quyền | `chmod +x backend/mvnw` |
| `Port 8088 already in use` | Backend đang chạy rồi | Tắt process cũ hoặc đổi port trong `application.yml` |
| Ảnh sản phẩm không hiện | Frontend chưa cấu hình backend URL | Kiểm tra `VITE_BACKEND_URL` trong `frontend/.env` |

## Cơ Sở Dữ Liệu

> Database: **MySQL** — `store` @ `localhost:3306`
> Quản lý: **PHPMyAdmin** tại `http://localhost/phpmyadmin`
> Schema tự động tạo bởi Hibernate (`ddl-auto: update`)

### Sơ Đồ Quan Hệ (ERD)

```mermaid
erDiagram
    users ||--o{ orders : "đặt hàng"
    users ||--o{ cart_items : "giỏ hàng"
    users ||--o{ reviews : "đánh giá"
    users ||--o{ addresses : "địa chỉ giao hàng"

    categories ||--o{ products : "chứa"
    categories ||--o{ categories : "danh mục con"

    products ||--o{ product_variants : "biến thể"
    products ||--o{ product_images : "hình ảnh"
    products ||--o{ reviews : "được đánh giá"

    product_variants ||--o{ cart_items : "trong giỏ"
    product_variants ||--o{ order_items : "được đặt"
    product_variants ||--o{ inventory_logs : "log kho"

    orders ||--o{ order_items : "chứa"
    orders ||--o| payments : "thanh toán"

    promotions ||--o{ promotion_products : "áp dụng"
    products ||--o{ promotion_products : "khuyến mãi"

    store_settings }|--|| store_settings : "cấu hình cửa hàng"
```

### Danh Sách Entity

| Entity | Bảng | Mô tả |
|--------|------|--------|
| `User` | `users` | Người dùng — Admin / Staff / Customer |
| `Address` | `addresses` | Địa chỉ giao hàng (tỉnh / quận / phường / đường) |
| `Category` | `categories` | Danh mục sản phẩm (hỗ trợ cha – con, có hình ảnh) |
| `Product` | `products` | Sản phẩm (tên, giá gốc, giá sale, thương hiệu, giới tính, nổi bật…) |
| `ProductVariant` | `product_variants` | Biến thể: Size + Màu + SKU + Số lượng tồn kho |
| `ProductImage` | `product_images` | Hình ảnh sản phẩm (nhiều ảnh / sản phẩm) |
| `Order` | `orders` | Đơn hàng |
| `OrderItem` | `order_items` | Chi tiết đơn — snapshot giá tại thời điểm đặt |
| `CartItem` | `cart_items` | Giỏ hàng |
| `Payment` | `payments` | Thanh toán (COD / Chuyển khoản) |
| `Review` | `reviews` | Đánh giá sản phẩm (1–5 ⭐) |
| `Promotion` | `promotions` | Mã khuyến mãi (% hoặc cố định) |
| `InventoryLog` | `inventory_logs` | Lịch sử nhập / xuất / điều chỉnh kho |
| `StoreSetting` | `store_settings` | Cấu hình cửa hàng (địa chỉ, hotline, MXH, bản quyền) |

### Luồng Trạng Thái Đơn Hàng

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: Đặt hàng (Chuyển khoản)
    [*] --> PENDING: Đặt hàng (COD)
    PENDING_PAYMENT --> PENDING: Thanh toán thành công
    PENDING_PAYMENT --> CANCELLED: Khách / nhân viên hủy
    PENDING --> CONFIRMED: Nhân viên xác nhận
    PENDING --> CANCELLED: Khách / nhân viên hủy
    CONFIRMED --> PROCESSING: Đang xử lý
    CONFIRMED --> CANCELLED: Nhân viên hủy
    PROCESSING --> SHIPPING: Giao hàng
    PROCESSING --> CANCELLED: Nhân viên hủy
    SHIPPING --> DELIVERED: Đã giao
    SHIPPING --> RETURNED: Trả hàng
    DELIVERED --> RETURNED: Trả hàng
    DELIVERED --> [*]
    CANCELLED --> [*]
    RETURNED --> [*]
```

> Các bước chuyển được kiểm tra ở `OrderServiceImpl.canTransition()` — bước sai quy trình trả lỗi 400.
> Khi vào `CANCELLED` hoặc `RETURNED`: tồn kho được hoàn lại; đơn đã thanh toán được hoàn tiền vào số dư (`REFUNDED`),
> chưa thanh toán thì thanh toán chuyển `FAILED`. Khi `DELIVERED`, thanh toán COD được ghi nhận `COMPLETED`.

---

## ⚙ Kiến Trúc Backend (Spring Boot)

### Cấu Trúc Thư Mục

```
backend/
├── pom.xml
├── mvnw / mvnw.cmd                          ← Maven Wrapper
├── run.command                               ← Script chạy trên macOS
├── src/main/java/com/cuahang/quanao/
│   ├── QuanAoApplication.java               ← Entry point
│   │
│   ├── config/
│   │   ├── SecurityConfig.java              ← Spring Security filter chain
│   │   ├── CorsConfig.java                  ← CORS cho frontend
│   │   ├── DataInitializer.java             ← Seed data (tài khoản mặc định)
│   │   ├── OpenApiConfig.java               ← Swagger UI / OpenAPI config
│   │   ├── PaymentProperties.java           ← Tài khoản nhận tiền + xác thực webhook
│   │   ├── WebMvcConfig.java                ← Static resource mapping (/uploads, /assets)
│   │   └── SpaController.java               ← SPA routing cho ngrok (serve index.html)
│   │
│   ├── security/
│   │   ├── JwtTokenProvider.java            ← Tạo & validate JWT token
│   │   ├── JwtAuthenticationFilter.java     ← Filter xác thực mỗi request
│   │   └── CustomUserDetailsService.java    ← Load user từ DB
│   │
│   ├── entity/                              ← JPA Entities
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
│   │   ├── InventoryLog.java
│   │   └── StoreSetting.java
│   │
│   ├── enums/
│   │   ├── Role.java                        ← ADMIN, STAFF, CUSTOMER
│   │   ├── Gender.java                      ← NAM, NU, UNISEX
│   │   ├── ProductSize.java                 ← XS → XXXL, FREE
│   │   ├── OrderStatus.java                 ← PENDING_PAYMENT → DELIVERED
│   │   ├── PaymentMethod.java               ← COD, BANK_TRANSFER
│   │   ├── PaymentStatus.java               ← PENDING, COMPLETED, FAILED, REFUNDED
│   │   ├── DiscountType.java                ← PERCENTAGE, FIXED_AMOUNT
│   │   └── InventoryType.java               ← IMPORT, EXPORT, ADJUSTMENT, RETURN
│   │
│   ├── repository/                          ← Spring Data JPA Repositories
│   │
│   ├── dto/
│   │   ├── request/                         ← Request DTOs
│   │   │   ├── LoginRequest.java
│   │   │   ├── RegisterRequest.java
│   │   │   ├── ProductRequest.java
│   │   │   ├── OrderRequest.java
│   │   │   ├── StoreSettingRequest.java
│   │   │   └── CartItemRequest.java
│   │   └── response/                        ← Response DTOs
│   │       ├── ApiResponse.java             ← Generic wrapper {success, message, data}
│   │       ├── JwtResponse.java
│   │       ├── ProductResponse.java
│   │       ├── OrderResponse.java
│   │       ├── CartResponse.java
│   │       ├── CategoryResponse.java
│   │       ├── UserResponse.java
│   │       ├── StoreSettingResponse.java
│   │       ├── DashboardStats.java
│   │       └── PagedResponse.java
│   │
│   ├── service/impl/
│   │   ├── AuthServiceImpl.java             ← Đăng nhập, đăng ký, JWT
│   │   ├── ProductServiceImpl.java          ← CRUD sản phẩm + biến thể
│   │   ├── OrderServiceImpl.java            ← Đặt hàng, cập nhật trạng thái
│   │   ├── CartServiceImpl.java             ← Giỏ hàng
│   │   ├── CategoryServiceImpl.java         ← Danh mục + upload ảnh
│   │   ├── DashboardServiceImpl.java        ← Thống kê doanh thu
│   │   ├── StoreSettingServiceImpl.java     ← Cài đặt cửa hàng
│   │   └── WebhookService.java              ← Xử lý webhook thanh toán
│   │
│   ├── controller/
│   │   ├── AuthController.java              ← /api/auth
│   │   ├── ProductController.java           ← /api/products
│   │   ├── OrderController.java             ← /api/orders
│   │   ├── CartController.java              ← /api/cart
│   │   ├── CategoryController.java          ← /api/categories
│   │   ├── UserController.java              ← /api/users
│   │   ├── AddressController.java           ← /api/addresses
│   │   ├── DashboardController.java         ← /api/dashboard
│   │   ├── StoreSettingController.java      ← /api/store-settings
│   │   ├── UploadController.java            ← /api/upload
│   │   └── WebhookController.java           ← /api/webhook/bank
│   │
│   └── exception/
│       ├── GlobalExceptionHandler.java
│       ├── ResourceNotFoundException.java
│       ├── BadRequestException.java
│       └── InsufficientStockException.java
│
└── src/main/resources/
    └── application.yml                      ← Cấu hình DB, JWT, CORS, Upload
```

### REST API Endpoints

| Prefix | Controller | Mô tả | Auth |
|--------|-----------|--------|------|
| `/api/auth` | AuthController | Đăng nhập, đăng ký | Public |
| `/api/products` | ProductController | CRUD sản phẩm, biến thể, ảnh | Public (GET) · STAFF+ (CUD) |
| `/api/categories` | CategoryController | CRUD danh mục + upload ảnh | Public (GET) · STAFF+ (CUD) |
| `/api/orders` | OrderController | Đặt hàng, quản lý đơn hàng | Đăng nhập (đơn của mình) · STAFF+ (xem tất cả, đổi trạng thái) |
| `/api/cart` | CartController | Giỏ hàng | CUSTOMER |
| `/api/users` | UserController | Quản lý tài khoản | ADMIN |
| `/api/addresses` | AddressController | Địa chỉ giao hàng | CUSTOMER |
| `/api/dashboard` | DashboardController | Thống kê doanh thu | ADMIN |
| `/api/settings` | StoreSettingController | Cấu hình cửa hàng | Public (`GET /public`) · ADMIN (PUT) |
| `/api/upload` | UploadController | Upload hình ảnh | STAFF+ |
| `/api/inventory` | InventoryController | Phiếu kho, lịch sử kho, cảnh báo sắp hết hàng | STAFF+ |
| `/api/promotions` | PromotionController | Mã khuyến mãi, kiểm tra mã | Đăng nhập (kiểm tra mã) · ADMIN (CUD) |
| `/api/reviews` | ReviewController | Đánh giá sản phẩm | Public (GET) · CUSTOMER (viết) · STAFF+ (duyệt/ẩn) |
| `/api/wishlist` | WishlistController | Danh sách yêu thích | CUSTOMER |
| `/api/webhook/bank` | WebhookController | Webhook báo giao dịch ngân hàng | Header `signature` hoặc Bearer token |

### Phân Quyền

| Vai trò | Quyền hạn |
|---------|-----------|
| `ADMIN` | Toàn quyền — quản lý users, sản phẩm, đơn hàng, khuyến mãi, kho, thống kê, cài đặt |
| `STAFF` | Quản lý sản phẩm, danh mục, đơn hàng, kho hàng, duyệt đánh giá (không xem Dashboard, Khuyến mãi, Người dùng, Cấu hình) |
| `CUSTOMER` | Mua sắm, giỏ hàng, đặt hàng, đánh giá, quản lý profile & địa chỉ |

### Luồng Xác Thực JWT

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
    DB-->>Client: JSON Response
```

---

## API Documentation (Swagger UI)

Project tích hợp **Swagger UI** (springdoc-openapi) để xem và test tất cả API trực tiếp trên trình duyệt.

### Truy cập

| URL | Mô tả |
|-----|--------|
| `http://localhost:8088/swagger-ui.html` | Giao diện Swagger UI |
| `http://localhost:8088/v3/api-docs` | OpenAPI 3.0 JSON spec |

### Cách sử dụng

1. **Mở Swagger UI** tại `http://localhost:8088/swagger-ui.html`
2. **Lấy JWT Token** — mở nhóm **Auth** → `POST /api/auth/login` → **Try it out** → nhập:
   ```json
   {
     "email": "admin@cuahang.com",
     "password": "admin123"
   }
   ```
3. **Copy token** từ response (`data.accessToken`)
4. **Nhấn Authorize** (nút 🔓 góc trên phải) → dán token → **Authorize**
5. Giờ có thể test tất cả API yêu cầu đăng nhập

### Danh sách nhóm API

| Nhóm | Mô tả |
|------|--------|
| **Auth** | Đăng nhập, đăng ký, thông tin user |
| **Products** | CRUD sản phẩm, biến thể, lọc & tìm kiếm |
| **Categories** | Quản lý danh mục + upload ảnh |
| **Orders** | Đặt hàng, quản lý đơn, cập nhật trạng thái |
| **Cart** | Giỏ hàng — thêm, sửa, xóa |
| **Users** | Quản lý tài khoản (Admin) |
| **Addresses** | Quản lý địa chỉ giao hàng |
| **Dashboard** | Thống kê doanh thu |
| **Settings** | Cài đặt cửa hàng |
| **Upload** | Upload hình ảnh sản phẩm |
| **Webhook** | Webhook báo giao dịch ngân hàng |

---

## Frontend React

### Cấu Trúc Thư Mục

```
frontend/
├── index.html
├── package.json
├── vite.config.js
├── run.command                       ← Script chạy trên macOS
├── .env                              ← VITE_API_URL, VITE_BACKEND_URL
├── src/
│   ├── main.jsx                      ← Entry point
│   ├── App.jsx                       ← React Router setup
│   │
│   ├── api/                          ← Axios + API modules
│   │   ├── axiosClient.js            ← Base instance + interceptors
│   │   ├── authApi.js
│   │   ├── productApi.js
│   │   ├── orderApi.js
│   │   ├── cartApi.js
│   │   ├── categoryApi.js
│   │   ├── addressApi.js
│   │   ├── userApi.js
│   │   ├── dashboardApi.js
│   │   └── settingApi.js
│   │
│   ├── components/
│   │   └── Layout/                   ← Navbar, Sidebar, Footer
│   │
│   ├── pages/
│   │   ├── Home/                     ← Trang chủ — banner, SP nổi bật (8 SP), cam kết
│   │   ├── Shop/                     ← Tất cả sản phẩm — lọc, tìm kiếm, phân trang
│   │   ├── ProductDetail/            ← Chi tiết SP — ảnh, size/màu, bảng size popup, đánh giá
│   │   ├── Cart/                     ← Giỏ hàng
│   │   ├── Checkout/                 ← Thanh toán — địa chỉ, mã KM, phương thức
│   │   ├── Payment/                  ← QR chuyển khoản ngân hàng
│   │   ├── OrderHistory/             ← Lịch sử đơn hàng
│   │   ├── Login/                    ← Đăng nhập
│   │   ├── Register/                 ← Đăng ký
│   │   ├── Maintenance/              ← Trang bảo trì (khi admin tắt website)
│   │   └── admin/
│   │       ├── Dashboard/            ← Thống kê tổng quan, biểu đồ doanh thu
│   │       ├── Products/             ← CRUD sản phẩm + biến thể + ảnh
│   │       ├── Orders/               ← Quản lý đơn hàng, cập nhật trạng thái
│   │       ├── Categories/           ← Quản lý danh mục + upload ảnh
│   │       ├── Users/                ← Quản lý người dùng, khóa/mở tài khoản
│   │       └── Settings/             ← Cài đặt cửa hàng (địa chỉ, hotline, MXH)
│   │
│   ├── context/
│   │   └── AuthContext.jsx           ← Auth state management (JWT, user info)
│   │
│   ├── utils/
│   │   └── helpers.js                ← Format VNĐ, image URL, trạng thái…
│   │
│   └── styles/
│       └── index.css                 ← Global CSS (design system)
```

### Các Trang Chính

| Trang | Route | Mô tả |
|-------|-------|--------|
| Trang chủ | `/` | Hero banner, sản phẩm nổi bật (4 featured + 4 bán chạy), cam kết dịch vụ |
| Tất cả sản phẩm | `/products` | Lọc theo danh mục / giá / giới tính, tìm kiếm, phân trang |
| Chi tiết SP | `/product/:slug` | Gallery ảnh, chọn size & màu, popup bảng kích cỡ, SKU, đánh giá |
| Giỏ hàng | `/cart` | Danh sách sản phẩm, cập nhật số lượng, xóa |
| Thanh toán | `/checkout` | Chọn địa chỉ, nhập mã khuyến mãi, chọn phương thức |
| Thanh toán QR | `/payment/:orderId` | Mã QR chuyển khoản VietQR, auto-polling |
| Lịch sử ĐH | `/orders` | Danh sách đơn hàng, theo dõi trạng thái |
| Đăng nhập | `/login` | Đăng nhập bằng email/password |
| Đăng ký | `/register` | Đăng ký tài khoản mới |
| Bảo trì | `/maintenance` | Hiển thị khi admin tắt website |
| Admin Dashboard | `/admin` | Thống kê tổng quan, biểu đồ doanh thu theo ngày/tháng |
| Admin Sản phẩm | `/admin/products` | CRUD sản phẩm, quản lý biến thể & ảnh |
| Admin Đơn hàng | `/admin/orders` | Xem, xác nhận, cập nhật trạng thái đơn |
| Admin Danh mục | `/admin/categories` | CRUD danh mục cha – con, upload ảnh danh mục |
| Admin Users | `/admin/users` | Quản lý tài khoản, khóa/mở, phân quyền |
| Admin Cài đặt | `/admin/settings` | Địa chỉ, hotline, email, MXH, bật/tắt website |

---

## Tích Hợp Thanh Toán — Webhook Ngân Hàng

Hệ thống hỗ trợ **2 phương thức thanh toán**:

| Phương thức | Trạng thái ban đầu | Xác nhận |
|-------------|-------------------|----------|
| **COD** — Thanh toán khi nhận hàng | `PENDING` | Thủ công (admin) |
| **Chuyển khoản** — QR VietQR | `PENDING_PAYMENT` | Tự động qua Webhook |

### Luồng Thanh Toán Chuyển Khoản

```mermaid
sequenceDiagram
    participant U as Khách hàng
    participant FE as Frontend
    participant BE as Backend
    participant NH as Dịch vụ báo giao dịch ngân hàng

    U->>FE: Chọn "Chuyển khoản" & Đặt hàng
    FE->>BE: POST /api/orders (paymentMethod=BANK_TRANSFER)
    BE->>FE: Order (PENDING_PAYMENT + bankInfo + QR)
    FE->>U: Hiển thị QR VietQR + thông tin chuyển khoản
    Note over U: Khách chuyển khoản qua app ngân hàng
    NH->>BE: POST /api/webhook/bank (header signature)
    BE->>BE: Xác thực chữ ký → match mã đơn → kiểm tra số tiền
    BE->>BE: Payment → COMPLETED, Order → PENDING
    FE->>BE: Polling GET /api/orders/{id} mỗi 5s
    BE->>FE: payment.status = COMPLETED
    FE->>U: "Thanh toán thành công!"
```

### Chi Tiết Xử Lý

1. **Tạo đơn** — Khi khách chọn chuyển khoản, đơn hàng được tạo với `PENDING_PAYMENT` và `payment.status = PENDING`
2. **Hiển thị QR** — Frontend sinh mã QR VietQR với số tiền + nội dung chuyển khoản = mã đơn hàng (VD: `DH-20260502-001`)
3. **Webhook** — Khi tiền về tài khoản, dịch vụ báo giao dịch gửi POST đến `/api/webhook/bank`. Backend xác thực chữ ký (hoặc token), tìm mã đơn trong nội dung giao dịch, kiểm tra số tiền → cập nhật trạng thái
4. **Polling** — Frontend tự polling trạng thái mỗi 5 giây. Khi phát hiện thanh toán thành công → hiển thị thông báo
5. **Đổi phương thức** — Khách có thể chuyển từ chuyển khoản sang COD khi đơn đang ở `PENDING_PAYMENT`

### Webhook báo giao dịch ngân hàng

Backend nhận webhook tại một địa chỉ duy nhất `POST /api/webhook/bank`:

- Xác thực bằng header `signature` = `BANK_WEBHOOK_SIGNATURE`, hoặc `Authorization: Bearer <token>` = `BANK_WEBHOOK_TOKEN` (so sánh thời gian hằng). Không khớp, hoặc chưa cấu hình, thì trả 401.
- Body: `{"status":"success","transactions":[{"transactionID","amount","description","transactionDate","type"}]}`. Cũng nhận `"status":true` và danh sách tên `"data"`. Đã xác thực thì trả HTTP 200 `{"status":true,"msg":"OK"}`.
- Quy tắc xác nhận: tiền vào (`IN`), nội dung có mã đơn, đơn đang `PENDING_PAYMENT`, đủ số tiền. Gửi lại cùng giao dịch không xác nhận lần hai. Tiền về sau khi đơn đã hủy thì ghi cảnh báo "CẦN HOÀN TIỀN".
- Chạy trên máy cá nhân: `start-public.sh.command` mở ngrok cho cả website và in sẵn URL webhook; hoặc dùng `python3 ../result/MoWebhookCongKhai.py` (thư mục BTL). Nhập URL đó vào trang cấu hình của dịch vụ.

---

## Kiểm Thử

Bộ kiểm thử tự động nằm trong `backend/src/test` và **không cần bật MySQL** (dùng H2 trong bộ nhớ, chế độ `MODE=MySQL`,
cấu hình ở `src/test/resources/application-test.yml`).

```bash
cd backend
./mvnw test        # Windows: mvnw.cmd test
```

| Loại | Lớp test | Nội dung |
|------|----------|----------|
| Unit (JUnit 5 + Mockito) | `OrderServiceImplTest` | Đặt hàng, tính tiền/phí ship/khuyến mãi, hủy đơn, máy trạng thái, hoàn kho/hoàn tiền, phân quyền xem đơn |
| | `PromotionServiceImplTest` | Kiểm tra & tạo mã khuyến mãi |
| | `CartAndInventoryServiceTest` | Giỏ hàng, phiếu kho, cảnh báo sắp hết hàng |
| | `AuthAndWebhookServiceTest` | Đăng ký, đổi/quên mật khẩu, webhook ngân hàng (chữ ký và Bearer token) |
| Integration (`@SpringBootTest` + MockMvc) | `ApiIntegrationTest` | Gọi API thật với JWT: xác thực, phân quyền 401/403, luồng mua hàng đầu–cuối, webhook |

Kết quả hiện tại: **107 lượt chạy (93 ca kiểm thử) — 0 lỗi**.

---

## Cấu Trúc Project Tổng Quan

```
Clothing-Store-Manage-Website/
├── backend/                  ← Spring Boot REST API (Java 17)
│   ├── src/
│   ├── pom.xml
│   ├── mvnw                  ← Maven Wrapper
│   └── run.command           ← Script chạy macOS
├── frontend/                 ← React + Vite SPA
│   ├── src/
│   ├── package.json
│   ├── .env.ngrok            ← Cấu hình cho chế độ public (relative URL)
│   └── run.command           ← Script chạy macOS
├── start-public.sh.command   ← Script public qua ngrok (double-click)
├── start-public.sh           ← Script public qua ngrok (terminal)
├── .gitignore
└── README.md
```

---

## Chia Sẻ Website Qua Ngrok

Để cho bạn bè truy cập website từ internet (không cần deploy):

### Yêu cầu
- Cài ngrok: `brew install ngrok` (macOS)
- Đăng ký tài khoản miễn phí tại [ngrok.com](https://ngrok.com)
- Chạy `ngrok config add-authtoken <token>` một lần

### Cách sử dụng

Double-click file `start-public.sh.command` hoặc chạy:

```bash
./start-public.sh
```

Script tự động:
1. Dọn dẹp services cũ (backend + ngrok)
2. Build frontend với relative URL
3. Khởi động backend (serve cả frontend từ `dist/`)
4. Mở ngrok tunnel → hiển thị URL công khai

| Thành phần | URL |
|------------|-----|
| Website | `https://xxx.ngrok-free.dev` |
| API | `https://xxx.ngrok-free.dev/api` |
| Webhook | `https://xxx.ngrok-free.dev/api/webhook/bank` |

> **Lưu ý**: Ngrok free tier chỉ hỗ trợ 1 tunnel. Mỗi lần restart ngrok, URL sẽ đổi.

---

## License

This project is for educational purposes.
