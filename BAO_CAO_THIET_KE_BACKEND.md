# Báo cáo thiết kế backend - Hệ thống quản lý cửa hàng quần áo

Ngày lập báo cáo: 22/05/2026

Dự án: Clothing Store Management Website

Backend: Java 17, Spring Boot 3.2.5, Spring Security, Spring Data JPA, MySQL, JWT, Swagger/OpenAPI, Web2M webhook.

## 1. Mục tiêu backend

Backend của hệ thống chịu trách nhiệm cung cấp REST API cho website bán và quản lý quần áo. Các nghiệp vụ chính gồm:

- Xác thực người dùng bằng email, mật khẩu và JWT.
- Phân quyền theo vai trò `ADMIN`, `STAFF`, `CUSTOMER`.
- Quản lý sản phẩm, biến thể sản phẩm, hình ảnh và danh mục.
- Quản lý giỏ hàng, địa chỉ giao hàng, đơn hàng và thanh toán.
- Quản lý khuyến mãi, đánh giá sản phẩm, tồn kho, wishlist.
- Cung cấp thống kê dashboard cho quản trị.
- Upload ảnh sản phẩm/danh mục và phục vụ ảnh qua `/uploads/**`.
- Nhận webhook thanh toán ngân hàng từ Web2M để tự động cập nhật trạng thái đơn hàng.
- Cung cấp tài liệu API bằng Swagger UI.

## 2. Công nghệ và thư viện

| Thành phần | Công nghệ | Vai trò |
|---|---|---|
| Framework chính | Spring Boot 3.2.5 | Khởi chạy ứng dụng, REST API, cấu hình auto-configuration |
| Ngôn ngữ | Java 17 | Ngôn ngữ lập trình backend |
| Web layer | Spring MVC | Xây dựng controller, request mapping, JSON response |
| ORM | Spring Data JPA, Hibernate | Ánh xạ entity Java với bảng MySQL |
| Database | MySQL | Lưu người dùng, sản phẩm, đơn hàng, thanh toán |
| Security | Spring Security | Xác thực, phân quyền, filter JWT |
| Token | JJWT 0.12.5 | Sinh và kiểm tra JWT |
| Validation | Jakarta Validation | Kiểm tra dữ liệu request bằng annotation |
| Lombok | Lombok | Giảm boilerplate getter, setter, builder |
| API docs | springdoc-openapi | Tạo Swagger UI |
| Dotenv | spring-dotenv | Đọc biến môi trường từ file `.env` |
| Build | Maven Wrapper | Build/chạy project không cần cài Maven riêng |

## 3. Cấu trúc backend

```text
backend/
├── pom.xml
├── .env.example
├── run.command
├── mvnw, mvnw.cmd, mvnwDebug, mvnwDebug.cmd
├── .mvn/wrapper/
├── src/main/resources/application.yml
└── src/main/java/com/cuahang/quanao/
    ├── QuanAoApplication.java
    ├── config/
    ├── controller/
    ├── dto/
    │   ├── request/
    │   └── response/
    ├── entity/
    ├── enums/
    ├── exception/
    ├── repository/
    ├── security/
    └── service/
        └── impl/
```

Ý nghĩa các tầng:

- `controller`: nhận HTTP request, đọc tham số/body, gọi service và trả `ApiResponse`.
- `service`: chứa nghiệp vụ chính như đặt hàng, trừ kho, tính giảm giá, kiểm tra đánh giá.
- `repository`: giao tiếp database qua Spring Data JPA.
- `entity`: mô hình bảng database và quan hệ giữa các bảng.
- `dto/request`: định nghĩa dữ liệu client gửi lên.
- `dto/response`: định nghĩa dữ liệu backend trả về cho frontend.
- `security`: xử lý JWT, tải thông tin người dùng và gắn authentication vào request.
- `config`: cấu hình security, CORS, upload, Swagger, Web2M, seed data.
- `exception`: chuẩn hóa lỗi API.
- `enums`: tập giá trị cố định cho vai trò, trạng thái đơn, thanh toán, giới tính, loại tồn kho.

## 4. Kiến trúc xử lý request

Luồng request chuẩn:

```mermaid
flowchart LR
    A["Frontend React"] --> B["REST Controller"]
    B --> C["Service"]
    C --> D["Repository"]
    D --> E["MySQL Database"]
    C --> F["DTO Response"]
    F --> B
    B --> A
```

Luồng request có JWT:

```mermaid
flowchart TD
    A["Client gọi API kèm Authorization: Bearer token"] --> B["JwtAuthenticationFilter"]
    B --> C{"Token hợp lệ?"}
    C -- "Không" --> D["Request đi tiếp nhưng không có user xác thực"]
    C -- "Có" --> E["JwtTokenProvider lấy email từ token"]
    E --> F["CustomUserDetailsService load user từ DB"]
    F --> G["Đưa Authentication vào SecurityContext"]
    G --> H["Controller xử lý request"]
```

## 5. Cấu hình chính

File cấu hình chính là `backend/src/main/resources/application.yml`.

| Nhóm cấu hình | Ý nghĩa |
|---|---|
| `spring.datasource` | Kết nối MySQL database `store` ở `localhost:3306` |
| `spring.jpa.hibernate.ddl-auto=update` | Hibernate tự cập nhật bảng theo entity |
| `server.port=8088` | Backend chạy ở port 8088 |
| `spring.servlet.multipart` | Giới hạn upload file tối đa 10MB |
| `app.jwt.secret` | Secret ký JWT, có thể override bằng biến môi trường `JWT_SECRET` |
| `app.jwt.expiration` | Thời hạn JWT, mặc định 24 giờ |
| `app.upload.dir` | Thư mục lưu ảnh upload, mặc định `./uploads` |
| `app.cors.allowed-origins` | Danh sách frontend origin được phép gọi API |
| `web2m.*` | Token webhook và thông tin ngân hàng để tạo VietQR |
| `springdoc.*` | Đường dẫn Swagger UI và OpenAPI docs |

File `.env.example` là mẫu biến môi trường. Khi deploy thật nên tạo `.env`, đổi `JWT_SECRET`, cấu hình `WEB2M_TOKEN`, số tài khoản ngân hàng và CORS.

## 6. Thiết kế dữ liệu

### 6.1 Sơ đồ quan hệ chính

```mermaid
erDiagram
    User ||--o{ Address : has
    User ||--o{ Order : places
    User ||--o{ CartItem : owns
    User ||--o{ Review : writes
    User ||--o{ WishlistItem : saves
    User ||--o{ InventoryLog : creates
    User ||--o{ PasswordResetToken : owns

    Category ||--o{ Category : parent_child
    Category ||--o{ Product : contains
    Product ||--o{ ProductVariant : has
    Product ||--o{ ProductImage : has
    Product ||--o{ Review : receives
    Product ||--o{ WishlistItem : saved_in
    Product }o--o{ Promotion : applies

    ProductVariant ||--o{ CartItem : selected
    ProductVariant ||--o{ OrderItem : sold_as
    ProductVariant ||--o{ InventoryLog : tracked

    Order ||--o{ OrderItem : includes
    Order ||--|| Payment : has
```

### 6.2 Các bảng/entity chính

| Entity | Bảng | Chức năng |
|---|---|---|
| `User` | `users` | Tài khoản người dùng, mật khẩu đã mã hóa, role, trạng thái khóa, số dư |
| `Address` | `addresses` | Địa chỉ giao hàng của user |
| `Category` | `categories` | Danh mục sản phẩm, hỗ trợ danh mục cha-con |
| `Product` | `products` | Thông tin sản phẩm: tên, slug, mô tả, giá, brand, material, gender |
| `ProductVariant` | `product_variants` | Biến thể size/màu/SKU/tồn kho của sản phẩm |
| `ProductImage` | `product_images` | Danh sách ảnh sản phẩm |
| `CartItem` | `cart_items` | Sản phẩm trong giỏ hàng theo user và variant |
| `Order` | `orders` | Đơn hàng, tổng tiền, phí ship, giảm giá, trạng thái |
| `OrderItem` | `order_items` | Chi tiết từng dòng sản phẩm trong đơn |
| `Payment` | `payments` | Phương thức, trạng thái và mã giao dịch thanh toán |
| `Promotion` | `promotions` | Mã khuyến mãi phần trăm hoặc số tiền cố định |
| `Review` | `reviews` | Đánh giá sản phẩm, mỗi user chỉ đánh giá một lần mỗi sản phẩm |
| `InventoryLog` | `inventory_logs` | Nhật ký nhập/xuất/điều chỉnh/hoàn kho |
| `WishlistItem` | `wishlist_items` | Sản phẩm yêu thích của user |
| `PasswordResetToken` | `password_reset_tokens` | Token đặt lại mật khẩu có hạn dùng |
| `StoreSetting` | `store_settings` | Cài đặt cửa hàng, trạng thái website, thông tin liên hệ |

## 7. Phân quyền và bảo mật

Backend dùng Spring Security ở chế độ stateless:

- Không dùng session server-side.
- Client đăng nhập nhận JWT.
- Các request bảo vệ gửi header `Authorization: Bearer <token>`.
- `JwtAuthenticationFilter` chạy trước `UsernamePasswordAuthenticationFilter`.
- Role trong database được chuyển thành authority dạng `ROLE_ADMIN`, `ROLE_STAFF`, `ROLE_CUSTOMER`.
- Mật khẩu được mã hóa bằng BCrypt.

Quy tắc chính trong `SecurityConfig`:

| Nhóm endpoint | Quyền |
|---|---|
| `/api/auth/**` | Public theo cấu hình security |
| `/api/webhook/**` | Public ở Spring Security, nhưng kiểm tra Bearer token Web2M trong service |
| `GET /api/products/**` | Public |
| `GET /api/categories/**` | Public |
| `GET /api/reviews/**` | Public |
| `GET /api/settings/public` | Public |
| `/api/dashboard/**` | Chỉ `ADMIN` |
| `/api/users/**` | Chỉ `ADMIN` |
| Thêm/sửa/xóa category | `ADMIN` hoặc `STAFF` |
| Upload ảnh | `ADMIN` hoặc `STAFF` |
| Thêm/sửa/xóa product | `ADMIN` hoặc `STAFF` |
| `/api/inventory/**` | `ADMIN` hoặc `STAFF` |
| Các `/api/**` còn lại | Cần đăng nhập |

Lưu ý khi bảo vệ endpoint:

- `AuthController` đặt dưới `/api/auth/**`, nên theo cấu hình security toàn bộ nhóm này là public. Các API như `/api/auth/me`, `/api/auth/profile`, `/api/auth/password` vẫn cần user trong `SecurityContext`, vì vậy thực tế client phải gửi JWT.
- Một số controller dùng thêm `@PreAuthorize`, ví dụ `PromotionController`, `ReviewController`, `InventoryController`, `StoreSettingController`.

## 8. Chuẩn response và xử lý lỗi

Tất cả API chính trả về `ApiResponse<T>`:

```json
{
  "success": true,
  "message": "Thành công",
  "data": {}
}
```

Khi lỗi:

```json
{
  "success": false,
  "message": "Nội dung lỗi"
}
```

`GlobalExceptionHandler` xử lý tập trung:

- `ResourceNotFoundException`: trả HTTP 404.
- `BadRequestException`: trả HTTP 400.
- `InsufficientStockException`: trả HTTP 400.
- `BadCredentialsException`: trả HTTP 401 với thông báo sai email/mật khẩu.
- `DisabledException`: trả HTTP 401 khi tài khoản bị khóa.
- `MethodArgumentNotValidException`: trả HTTP 400 kèm lỗi từng field.
- `Exception`: trả HTTP 500.

## 9. Các luồng nghiệp vụ chính

### 9.1 Đăng ký và đăng nhập

1. Client gọi `POST /api/auth/register` hoặc `POST /api/auth/login`.
2. `AuthController` nhận request.
3. `AuthServiceImpl` kiểm tra email/mật khẩu.
4. Mật khẩu được mã hóa/so khớp bằng BCrypt.
5. `JwtTokenProvider` sinh JWT.
6. Backend trả `JwtResponse` gồm token và thông tin user.

### 9.2 Xem và lọc sản phẩm

1. Client gọi `GET /api/products`.
2. Có thể truyền `categoryId`, `gender`, `minPrice`, `maxPrice`, `keyword`, `page`, `size`, `sort`.
3. `ProductServiceImpl.filter` tạo `Pageable`, mở rộng category cha sang category con.
4. `ProductRepository.filterProducts` truy vấn theo điều kiện.
5. Service map `Product` sang `ProductResponse`, gồm variant, ảnh, rating trung bình, tồn kho.

### 9.3 Thêm vào giỏ hàng

1. User đăng nhập gọi `POST /api/cart/items`.
2. `CartServiceImpl` kiểm tra variant tồn tại.
3. Nếu giỏ đã có variant đó thì cộng số lượng.
4. Nếu chưa có thì tạo `CartItem`.
5. Trả lại toàn bộ giỏ hàng và tổng tiền.

### 9.4 Đặt hàng

```mermaid
flowchart TD
    A["User chọn địa chỉ, sản phẩm, thanh toán"] --> B["POST /api/orders"]
    B --> C["OrderServiceImpl.placeOrder"]
    C --> D["Kiểm tra địa chỉ"]
    D --> E["Kiểm tra variant và tồn kho"]
    E --> F["Tính subtotal"]
    F --> G["Áp dụng khuyến mãi nếu hợp lệ"]
    G --> H["Tính phí ship và total"]
    H --> I["Trừ tồn kho"]
    I --> J["Tạo Order, OrderItem, Payment"]
    J --> K["Xóa giỏ hàng"]
    K --> L["Trả OrderResponse"]
```

Quy tắc thanh toán:

- `COD`: đơn bắt đầu ở trạng thái `PENDING`, payment `PENDING`.
- `BANK_TRANSFER`: đơn bắt đầu ở trạng thái `PENDING_PAYMENT`, chờ webhook ngân hàng.
- `BALANCE`: kiểm tra số dư user; nếu đủ thì trừ số dư ngay, payment `COMPLETED`, order `PENDING`.

### 9.5 Webhook chuyển khoản ngân hàng

1. Web2M gửi `POST /api/webhook/web2m`.
2. `WebhookController` đọc header `Authorization`.
3. `WebhookService.validateToken` kiểm tra token Web2M.
4. `WebhookService.processWebhookData` chỉ xử lý giao dịch tiền vào `type=IN`.
5. Regex tìm mã đơn dạng `DHyyyyMMddHHmmssXXXX` trong mô tả giao dịch.
6. Nếu số tiền giao dịch >= số tiền đơn, payment chuyển `COMPLETED`.
7. Order chuyển từ `PENDING_PAYMENT` sang `PENDING`.

### 9.6 Hủy đơn và hoàn tiền

- User chỉ được hủy đơn của chính mình.
- Chỉ được hủy khi đơn đang `PENDING` hoặc `PENDING_PAYMENT`.
- Khi hủy:
  - Order chuyển `CANCELLED`.
  - Nếu payment đã `COMPLETED`, tiền được hoàn vào `User.balance`.
  - Tồn kho của từng `OrderItem` được cộng lại.
  - Nếu payment chưa hoàn tất thì payment chuyển `FAILED`.

### 9.7 Đánh giá sản phẩm

- User chỉ được đánh giá sản phẩm đã mua và đơn phải ở trạng thái `DELIVERED`.
- Mỗi user chỉ đánh giá một lần cho một sản phẩm.
- Đánh giá mới đang được lưu `isApproved=true`.
- Khi user sửa đánh giá, `isApproved` được đặt lại `false`, cần admin/staff duyệt lại.

### 9.8 Quản lý tồn kho

- Admin/staff xem log tồn kho qua `/api/inventory/logs`.
- Xem sản phẩm sắp hết hàng qua `/api/inventory/low-stock`.
- Tạo log tồn kho qua `/api/inventory/logs`.
- Loại log:
  - `IMPORT`: nhập kho, cộng tồn.
  - `EXPORT`: xuất kho, trừ tồn nếu đủ.
  - `ADJUSTMENT`: đặt tồn kho bằng số lượng mới.
  - `RETURN`: hoàn hàng, cộng tồn.

## 10. Danh sách API backend

### 10.1 Auth

| Method | Endpoint | Chức năng |
|---|---|---|
| `POST` | `/api/auth/login` | Đăng nhập, trả JWT |
| `POST` | `/api/auth/register` | Đăng ký tài khoản customer, trả JWT |
| `GET` | `/api/auth/me` | Lấy thông tin user hiện tại |
| `PUT` | `/api/auth/profile` | Cập nhật họ tên, số điện thoại |
| `PUT` | `/api/auth/password` | Đổi mật khẩu |
| `POST` | `/api/auth/forgot-password` | Tạo reset token |
| `POST` | `/api/auth/reset-password` | Đặt lại mật khẩu bằng token |

### 10.2 Product

| Method | Endpoint | Chức năng |
|---|---|---|
| `GET` | `/api/products` | Lọc, tìm kiếm, phân trang sản phẩm |
| `GET` | `/api/products/featured` | Lấy sản phẩm nổi bật/bán chạy/mới nhất |
| `GET` | `/api/products/slug/{slug}` | Lấy sản phẩm theo slug và tăng view |
| `GET` | `/api/products/{id}` | Lấy sản phẩm theo id |
| `GET` | `/api/products/{id}/related` | Lấy sản phẩm liên quan |
| `POST` | `/api/products` | Tạo sản phẩm |
| `PUT` | `/api/products/{id}` | Cập nhật sản phẩm |
| `DELETE` | `/api/products/{id}` | Xóa mềm sản phẩm bằng `isActive=false` |

### 10.3 Category

| Method | Endpoint | Chức năng |
|---|---|---|
| `GET` | `/api/categories` | Lấy cây danh mục cha-con |
| `GET` | `/api/categories/flat` | Lấy danh sách danh mục phẳng |
| `GET` | `/api/categories/{id}` | Lấy chi tiết danh mục |
| `POST` | `/api/categories` | Tạo danh mục, có thể upload ảnh |
| `PUT` | `/api/categories/{id}` | Cập nhật danh mục |
| `DELETE` | `/api/categories/{id}` | Xóa mềm danh mục |

### 10.4 Cart

| Method | Endpoint | Chức năng |
|---|---|---|
| `GET` | `/api/cart` | Lấy giỏ hàng hiện tại |
| `POST` | `/api/cart/items` | Thêm variant vào giỏ |
| `PUT` | `/api/cart/items/{id}` | Cập nhật số lượng item |
| `DELETE` | `/api/cart/items/{id}` | Xóa item khỏi giỏ |
| `DELETE` | `/api/cart/clear` | Xóa toàn bộ giỏ hàng |

### 10.5 Order

| Method | Endpoint | Chức năng |
|---|---|---|
| `POST` | `/api/orders` | Đặt hàng |
| `GET` | `/api/orders/my-orders` | Lấy đơn hàng của user hiện tại |
| `GET` | `/api/orders` | Lấy danh sách đơn, có filter status |
| `GET` | `/api/orders/{id}` | Lấy chi tiết đơn |
| `PATCH` | `/api/orders/{id}/status` | Cập nhật trạng thái đơn |
| `PATCH` | `/api/orders/{id}/cancel` | User hủy đơn |
| `PATCH` | `/api/orders/{id}/payment-method` | Đổi phương thức thanh toán |
| `GET` | `/api/orders/{id}/bank-info` | Lấy thông tin ngân hàng/VietQR |

### 10.6 Các nhóm API khác

| Controller | Endpoint chính | Chức năng |
|---|---|---|
| `AddressController` | `/api/addresses` | CRUD cơ bản địa chỉ giao hàng, đặt mặc định |
| `UserController` | `/api/users` | Admin xem user, khóa/mở khóa tài khoản |
| `PromotionController` | `/api/promotions` | CRUD mã giảm giá và validate mã |
| `ReviewController` | `/api/reviews` | Xem, tạo, sửa, xóa, duyệt/từ chối đánh giá |
| `InventoryController` | `/api/inventory` | Xem log kho, cảnh báo tồn thấp, tạo log nhập/xuất |
| `WishlistController` | `/api/wishlist` | Xem, thêm, xóa sản phẩm yêu thích |
| `DashboardController` | `/api/dashboard/stats` | Thống kê doanh thu, đơn hàng, sản phẩm, khách hàng |
| `UploadController` | `/api/upload` | Upload nhiều ảnh |
| `StoreSettingController` | `/api/settings` | Xem/cập nhật cài đặt cửa hàng |
| `WebhookController` | `/api/webhook/web2m` | Nhận webhook thanh toán Web2M |

## 11. Chức năng từng file backend

### 11.1 File gốc backend

| File | Chức năng |
|---|---|
| `backend/pom.xml` | Khai báo project Maven, Spring Boot parent, Java 17, dependencies và plugin build |
| `backend/.env.example` | Mẫu biến môi trường cho JWT, upload, CORS, Web2M |
| `backend/run.command` | Script macOS chạy backend bằng Maven Wrapper |
| `backend/mvnw` | Maven Wrapper cho Linux/macOS |
| `backend/mvnw.cmd` | Maven Wrapper cho Windows |
| `backend/mvnwDebug` | Maven Wrapper chạy Maven debug trên Linux/macOS |
| `backend/mvnwDebug.cmd` | Maven Wrapper debug cho Windows |
| `backend/.mvn/wrapper/maven-wrapper.properties` | Cấu hình version Maven Wrapper sẽ tải/chạy |
| `backend/.mvn/wrapper/maven-wrapper.jar` | File jar của Maven Wrapper |
| `backend/mvnw.zip` | Gói Maven Wrapper nén |
| `backend/src/main/resources/application.yml` | Cấu hình ứng dụng Spring Boot |
| `backend/uploads/` | Thư mục runtime lưu ảnh upload |
| `backend/target/` | Thư mục build output do Maven tạo, không phải source chính |
| `backend/quanao.mv.db` | File database H2 cục bộ nếu từng chạy thử, không phải database MySQL chính của cấu hình hiện tại |
| `backend/.env` | File cấu hình môi trường thật trên máy local, không nên đưa secret vào báo cáo/nộp public |

### 11.2 Entry point

| File | Chức năng |
|---|---|
| `QuanAoApplication.java` | Class chính có `main`, gọi `SpringApplication.run` để khởi động toàn bộ backend |

### 11.3 Config

| File | Chức năng |
|---|---|
| `CorsConfig.java` | Tạo `CorsFilter`, cho phép frontend gọi API bằng các method GET/POST/PUT/PATCH/DELETE/OPTIONS |
| `DataInitializer.java` | Seed 3 tài khoản mặc định admin/staff/customer nếu database chưa có user |
| `OpenApiConfig.java` | Cấu hình Swagger/OpenAPI: tiêu đề, mô tả, JWT Bearer scheme, tài khoản test |
| `SecurityConfig.java` | Cấu hình Spring Security, phân quyền endpoint, stateless session, BCrypt, authentication manager |
| `SpaController.java` | Khi có `app.frontend.dir`, phục vụ `index.html` cho React SPA route |
| `Web2mProperties.java` | Bind cấu hình `web2m.*` từ `application.yml`/`.env` vào object Java |
| `WebMvcConfig.java` | Map `/uploads/**` vào thư mục upload; map asset frontend build nếu có `app.frontend.dir` |

### 11.4 Security

| File | Chức năng |
|---|---|
| `CustomUserDetailsService.java` | Load user theo email từ database, chuyển role thành authority cho Spring Security |
| `JwtAuthenticationFilter.java` | Đọc Bearer token từ header, validate token, đưa authentication vào `SecurityContext` |
| `JwtTokenProvider.java` | Sinh JWT, lấy email từ JWT, kiểm tra token hợp lệ/hết hạn/chữ ký |

### 11.5 Exception

| File | Chức năng |
|---|---|
| `BadRequestException.java` | Exception cho lỗi dữ liệu/nghiệp vụ HTTP 400 |
| `InsufficientStockException.java` | Exception riêng khi tồn kho không đủ |
| `ResourceNotFoundException.java` | Exception cho lỗi không tìm thấy dữ liệu HTTP 404 |
| `GlobalExceptionHandler.java` | Bắt exception toàn cục và chuyển thành `ApiResponse` thống nhất |

### 11.6 Enums

| File | Giá trị | Chức năng |
|---|---|---|
| `Role.java` | `ADMIN`, `STAFF`, `CUSTOMER` | Vai trò người dùng |
| `Gender.java` | `NAM`, `NU`, `UNISEX` | Giới tính/nhóm sản phẩm |
| `ProductSize.java` | `XS` đến `XXXL`, `FREE`, `SIZE_28` đến `SIZE_34` | Tập size sản phẩm tham khảo |
| `DiscountType.java` | `PERCENTAGE`, `FIXED_AMOUNT` | Loại mã giảm giá |
| `PaymentMethod.java` | `COD`, `BANK_TRANSFER`, `MOMO`, `VNPAY`, `BALANCE` | Phương thức thanh toán |
| `OrderStatus.java` | `PENDING_PAYMENT`, `PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPING`, `DELIVERED`, `CANCELLED`, `RETURNED` | Trạng thái đơn hàng |
| `PaymentStatus.java` | `PENDING`, `COMPLETED`, `FAILED`, `REFUNDED` | Trạng thái thanh toán |
| `InventoryType.java` | `IMPORT`, `EXPORT`, `ADJUSTMENT`, `RETURN` | Loại biến động kho |

### 11.7 Entity

| File | Chức năng |
|---|---|
| `User.java` | Entity tài khoản; lưu email, password, fullName, phone, avatar, role, active, lockReason, balance, quan hệ address/order |
| `Address.java` | Entity địa chỉ giao hàng; thuộc về một user, có receiver, phone, province/district/ward/street, mặc định |
| `Category.java` | Entity danh mục; có slug, ảnh, sortOrder, active, parent/children và danh sách sản phẩm |
| `Product.java` | Entity sản phẩm; thuộc category, có giá, giới tính, featured, active, viewCount, variants, images, reviews |
| `ProductVariant.java` | Entity biến thể sản phẩm; size, color, colorCode, imageIndex, SKU unique, priceAdjustment, stockQuantity |
| `ProductImage.java` | Entity ảnh sản phẩm; lưu imageUrl, altText, sortOrder, isPrimary |
| `CartItem.java` | Entity item giỏ hàng; unique theo `user_id` và `variant_id`, có quantity |
| `Order.java` | Entity đơn hàng; lưu mã đơn, user, thông tin nhận hàng, tiền hàng, phí ship, giảm giá, tổng tiền, status, payment |
| `OrderItem.java` | Entity dòng sản phẩm trong đơn; snapshot tên sản phẩm, size, color, số lượng, giá tại thời điểm mua |
| `Payment.java` | Entity thanh toán; one-to-one với order, lưu method, status, amount, transactionId, paidAt |
| `Promotion.java` | Entity khuyến mãi; code, loại giảm giá, giá trị, điều kiện tối thiểu, giới hạn lượt dùng, ngày hiệu lực, sản phẩm áp dụng |
| `Review.java` | Entity đánh giá; unique theo product-user, lưu rating, comment, isApproved |
| `InventoryLog.java` | Entity nhật ký kho; variant, type, quantity, note, người tạo |
| `WishlistItem.java` | Entity sản phẩm yêu thích; unique theo user-product |
| `PasswordResetToken.java` | Entity token reset password; token unique, user, expiryDate, used, hàm `isExpired()` |
| `StoreSetting.java` | Entity cài đặt cửa hàng; dùng id cố định `1`, lưu trạng thái website và thông tin liên hệ |

### 11.8 Repository

| File | Chức năng |
|---|---|
| `UserRepository.java` | Tìm user theo email, kiểm tra email tồn tại, tìm/count theo role, tìm theo tên |
| `AddressRepository.java` | CRUD địa chỉ và lấy địa chỉ theo user |
| `CategoryRepository.java` | Tìm category theo slug, lấy cây category active, lấy category con, kiểm tra slug |
| `ProductRepository.java` | Tìm product theo slug, lọc sản phẩm, lấy featured, related, bán chạy, mới nhất, count active |
| `ProductVariantRepository.java` | Tìm variant theo product, tìm tồn thấp, xóa variant theo product bằng JPQL |
| `ProductImageRepository.java` | Tìm ảnh theo product và sortOrder, xóa ảnh theo product bằng JPQL |
| `CartItemRepository.java` | Tìm giỏ hàng theo user, tìm item theo user-variant, xóa giỏ theo user |
| `OrderRepository.java` | Tìm đơn theo user/status/orderCode, tính doanh thu, đếm đơn, kiểm tra user đã mua sản phẩm |
| `OrderItemRepository.java` | Repository CRUD cơ bản cho chi tiết đơn |
| `PaymentRepository.java` | Tìm payment theo order |
| `PromotionRepository.java` | Tìm và kiểm tra mã khuyến mãi theo code |
| `ReviewRepository.java` | Lấy review đã duyệt theo product, kiểm tra user đã review, tính rating trung bình |
| `InventoryLogRepository.java` | CRUD log kho, lấy log theo variant |
| `WishlistItemRepository.java` | Lấy wishlist theo user, kiểm tra/tìm/xóa theo user-product |
| `PasswordResetTokenRepository.java` | Tìm reset token theo chuỗi token |
| `StoreSettingRepository.java` | CRUD cài đặt cửa hàng |

### 11.9 DTO request

| File | Chức năng |
|---|---|
| `LoginRequest.java` | Body đăng nhập: email, password |
| `RegisterRequest.java` | Body đăng ký: email, password, fullName, phone |
| `UpdateProfileRequest.java` | Body cập nhật profile: fullName, phone |
| `ChangePasswordRequest.java` | Body đổi mật khẩu: currentPassword, newPassword |
| `ForgotPasswordRequest.java` | Body yêu cầu quên mật khẩu: email |
| `ResetPasswordRequest.java` | Body đặt lại mật khẩu: token, newPassword |
| `ProductRequest.java` | Body tạo/cập nhật product, gồm thông tin sản phẩm, variants và imageUrls |
| `CartItemRequest.java` | Body thêm vào giỏ: variantId, quantity |
| `OrderRequest.java` | Body đặt hàng: addressId, note, promotionCode, paymentMethod, items |
| `PromotionRequest.java` | Body tạo/cập nhật mã giảm giá: code, name, discount, thời gian, productIds |
| `ReviewRequest.java` | Body tạo/sửa review: rating 1-5 và comment |
| `InventoryRequest.java` | Body tạo log kho: variantId, type, quantity, note |
| `StoreSettingRequest.java` | Body cập nhật setting cửa hàng |

### 11.10 DTO response

| File | Chức năng |
|---|---|
| `ApiResponse.java` | Wrapper response chuẩn: success, message, data |
| `JwtResponse.java` | Response đăng nhập/đăng ký: accessToken, tokenType, user |
| `UserResponse.java` | Thông tin user trả về frontend |
| `CategoryResponse.java` | Thông tin category, có children để hiển thị cây |
| `ProductResponse.java` | Thông tin product đầy đủ, gồm variant, ảnh, rating, tồn kho |
| `CartResponse.java` | Giỏ hàng, danh sách item, tổng tiền, tổng số lượng |
| `OrderResponse.java` | Chi tiết đơn hàng, item, payment, thông tin customer, refund |
| `PagedResponse.java` | Wrapper dữ liệu phân trang |
| `DashboardStats.java` | Dữ liệu dashboard: doanh thu, đơn, sản phẩm, khách hàng, chart 7 ngày |
| `StoreSettingResponse.java` | Cài đặt cửa hàng trả về frontend |
| `PromotionResponse.java` | Thông tin mã khuyến mãi |
| `PromotionValidationResponse.java` | Kết quả validate mã khuyến mãi và số tiền giảm |
| `ReviewResponse.java` | Thông tin đánh giá sản phẩm |
| `InventoryLogResponse.java` | Thông tin log kho hoặc sản phẩm tồn thấp |
| `WishlistItemResponse.java` | Thông tin sản phẩm trong wishlist |

### 11.11 Service

| File | Chức năng |
|---|---|
| `StoreSettingService.java` | Interface định nghĩa hàm lấy/cập nhật setting |
| `AuthServiceImpl.java` | Xử lý login, register, lấy user hiện tại, cập nhật profile, đổi/reset mật khẩu, map user response |
| `ProductServiceImpl.java` | CRUD product, sinh slug/SKU, quản lý variants/images, lọc sản phẩm, featured, related, map response |
| `CategoryServiceImpl.java` | Lấy category dạng cây/phẳng, tạo/sửa/xóa mềm category, sinh slug |
| `CartServiceImpl.java` | Lấy giỏ hàng, thêm/cập nhật/xóa/clear item, tính tổng tiền |
| `OrderServiceImpl.java` | Đặt hàng, trừ/hoàn kho, tính giá/ship/discount, tạo payment, hủy đơn, đổi payment, VietQR, cập nhật status |
| `PromotionServiceImpl.java` | CRUD mã giảm giá, validate mã, tính discount theo phần trăm hoặc số tiền |
| `ReviewServiceImpl.java` | Lấy review, kiểm tra quyền review sau khi mua, tạo/sửa/xóa review, approve/reject |
| `InventoryServiceImpl.java` | Xem log kho, xem tồn thấp, tạo log nhập/xuất/điều chỉnh/hoàn và cập nhật tồn |
| `WishlistServiceImpl.java` | Lấy wishlist, thêm/xóa sản phẩm yêu thích |
| `DashboardServiceImpl.java` | Tính doanh thu hôm nay/tháng, tổng đơn, đơn chờ, sản phẩm, khách hàng và chart 7 ngày |
| `StoreSettingServiceImpl.java` | Lấy hoặc tạo setting mặc định id=1, cập nhật thông tin cửa hàng |
| `WebhookService.java` | Xác thực token Web2M, đọc transaction webhook, match mã đơn, cập nhật payment/order |

### 11.12 Controller

| File | Chức năng |
|---|---|
| `AuthController.java` | API xác thực: login, register, me, profile, password, forgot/reset password |
| `ProductController.java` | API sản phẩm: filter, featured, slug, detail, related, create/update/delete |
| `CategoryController.java` | API danh mục: tree/flat/detail, tạo/sửa/xóa, lưu ảnh category |
| `CartController.java` | API giỏ hàng: xem, thêm item, sửa số lượng, xóa item, clear |
| `OrderController.java` | API đơn hàng: đặt hàng, đơn của tôi, danh sách, detail, status, cancel, payment method, bank info |
| `AddressController.java` | API địa chỉ: xem danh sách, tạo, đặt mặc định, xóa |
| `UserController.java` | API admin quản lý user: danh sách và khóa/mở khóa tài khoản |
| `PromotionController.java` | API khuyến mãi: danh sách, detail, create/update/delete, validate |
| `ReviewController.java` | API đánh giá: product reviews, all reviews, can-review, create/update/delete, approve/reject |
| `InventoryController.java` | API kho: log, low-stock, tạo log |
| `WishlistController.java` | API wishlist: xem, thêm, xóa |
| `DashboardController.java` | API dashboard stats cho admin |
| `UploadController.java` | API upload nhiều file ảnh, validate content type là image |
| `StoreSettingController.java` | API setting: public get và admin update |
| `WebhookController.java` | API webhook Web2M: nhận payload, kiểm tra token, gọi service xử lý |

## 12. Điểm cần chú ý khi thuyết trình/bảo vệ

- Hệ thống dùng kiến trúc nhiều tầng rõ ràng: Controller -> Service -> Repository -> Entity -> Database.
- DTO giúp không expose trực tiếp toàn bộ entity ra frontend.
- `ApiResponse` giúp response thống nhất.
- JWT giúp backend stateless, phù hợp SPA React.
- `@Transactional` được đặt ở nghiệp vụ có nhiều thao tác database như đặt hàng, cập nhật product, hủy đơn, nhập/xuất kho.
- Đơn hàng lưu snapshot `productName`, `size`, `color`, `unitPrice` trong `OrderItem`, vì sau này sản phẩm có đổi tên/giá thì lịch sử đơn vẫn đúng.
- Tồn kho được trừ ngay khi đặt hàng và được hoàn lại khi hủy đơn hợp lệ.
- Thanh toán chuyển khoản dùng order code trong nội dung chuyển khoản để match webhook.
- `StoreSetting` dùng id cố định `1`, phù hợp vì toàn hệ thống chỉ cần một bản ghi setting.
- Product/category dùng xóa mềm bằng `isActive=false`, tránh mất dữ liệu lịch sử.

## 13. Một số hạn chế và hướng cải thiện

Các điểm này không làm mất chức năng chính, nhưng nên biết để trả lời khi giáo viên hỏi:

- API `/api/auth/me`, `/api/auth/profile`, `/api/auth/password` nằm trong nhóm `/api/auth/**` đang được permitAll ở security config; logic vẫn cần JWT nhưng phân quyền có thể cấu hình chặt hơn.
- `CartController.removeItem` và `AddressController.delete` nên kiểm tra tài nguyên có thuộc user hiện tại không trước khi xóa.
- `AddressController.setDefault` nên báo lỗi nếu id địa chỉ không thuộc user.
- `ReviewController.createReview` trả message "chờ phê duyệt" nhưng service đang set `isApproved=true` cho review mới.
- Mã khuyến mãi có quan hệ productIds nhưng khi đặt hàng hiện đang validate chủ yếu theo code/thời gian/minOrder/usage, chưa kiểm tra sản phẩm áp dụng trong đơn.
- CORS hiện dùng allowed origin pattern `*`; khi deploy production nên giới hạn domain thật.
- Forgot password hiện trả token trực tiếp trong response; production nên gửi email và không trả token ra client công khai.

## 14. Lộ trình học source để nắm toàn bộ backend

Nên đọc theo thứ tự sau:

1. `application.yml`, `pom.xml`, `QuanAoApplication.java` để hiểu cách app chạy.
2. `entity/` và `enums/` để hiểu database.
3. `repository/` để hiểu các query.
4. `security/` và `SecurityConfig.java` để hiểu JWT/phân quyền.
5. `dto/request` và `dto/response` để hiểu input/output API.
6. `controller/` để biết endpoint nào gọi service nào.
7. `service/impl/` để hiểu nghiệp vụ thật.
8. `exception/` để hiểu cách lỗi được trả về frontend.
9. Chạy Swagger tại `http://localhost:8088/swagger-ui.html` để thử API.

## 15. Câu trả lời ngắn khi bảo vệ

Backend được thiết kế theo mô hình REST API nhiều tầng. Controller chỉ nhận request và trả response; Service xử lý nghiệp vụ; Repository truy vấn database; Entity ánh xạ bảng MySQL; DTO chuẩn hóa dữ liệu vào/ra; Security xử lý JWT và phân quyền; Exception Handler chuẩn hóa lỗi. Các nghiệp vụ quan trọng nhất là xác thực, quản lý sản phẩm/danh mục, giỏ hàng, đặt hàng, trừ và hoàn kho, thanh toán COD/chuyển khoản/số dư, khuyến mãi, đánh giá, wishlist, dashboard và cấu hình cửa hàng.
